import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;
import java.util.Map;

//server class for client connections
public class Server {
    //map to store client info
    private static Map<String, ClientInfo> clientWriters = new HashMap<>();
    //stores user id of the current coordinator
    private static String coordinatorId = null;
    //boolean to control server loop
    private static volatile boolean running = true;
    //Singleton pattern instance (Design patterns)
    private static Server instance = null;
    //listens on incoming client connections
    private ServerSocket serverSocket;
    //loads the port no.
    private final int port;

    //private constructor to prevent direct instantiation (Singleton)
    private Server(int port) throws IOException {
        this.port = port; //assigns port no.
        serverSocket = new ServerSocket(port);
    }

    //gets server instance
    public static Server getInstance(int port) throws IOException {
        //checks if its empty otherwise creates a new one
        if (instance == null) {
            synchronized (Server.class) {
                if (instance == null) {
                    instance = new Server(port);
                }
            }
        }
        return instance; //returns singleton instance
    }

    //port set to 5050
    public static Server getInstance() throws IOException {
        return getInstance(5050);
    }

    //method to start the server and handle incoming client connections
    public void start() {
        //log of the server
        System.out.println("Server is starting on port " + port + "...");
        try {
            System.out.println("Server is running and waiting on connections...");
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                running = false; //stops the server loop
                broadcastMessage("Server is shutting down...");
                //synchronises all clientWriters to avoid concurrency
                synchronized (clientWriters) {
                    //iterates thru the connected clients
                    for (ClientInfo client : clientWriters.values()) {
                        try {
                            //notifies the client that server is shutting down
                            client.out.writeUTF("SERVER_SHUTDOWN");
                            //closes the socket
                            client.socket.close();
                        } catch (IOException e) {
                            e.printStackTrace(); //logs any errors during shutdown
                        }
                    }
                    clientWriters.clear(); //clears the client map
                    coordinatorId = null; //resets the coordinator
                    System.out.println("Server shutdown hook: State reset.");
                }
                try {
                    serverSocket.close(); //closes the server socket
                } catch (IOException e) {
                    e.printStackTrace(); //logs any errors during socket closure
                }
            }));

            //main server loop
            while (running) {
                new ClientHandler(serverSocket.accept()).start();
            }
            //logs error if server fails to start
        } catch (IOException e) {
            System.err.println("Failed to start the server on port " + port + ": " + e.getMessage());
            e.printStackTrace();
        }
    }

    //stores client information
    private static class ClientInfo {
        DataOutputStream out; //output stream to send messages to the client
        Socket socket; //socket for the client connection

        //constructor 
        ClientInfo(DataOutputStream out, Socket socket) {
            this.out = out;
            this.socket = socket;
        }
    }

    //handles individual client connections
    private static class ClientHandler extends Thread {
        private Socket socket;
        private DataOutputStream out;
        private DataInputStream in;
        private String userId;

        public ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try {
                in = new DataInputStream(socket.getInputStream());
                out = new DataOutputStream(socket.getOutputStream());

                //reads the user id sent by the client
                userId = in.readUTF();
                synchronized (clientWriters) {
                    //checks if user id is already in use
                    if (clientWriters.containsKey(userId)) {
                        out.writeUTF("ERROR: ID already in use. Please choose a different ID.");
                        socket.close();
                        return;
                    }
                    //checks if this is the first client to make them either coordinator or the member
                    if (clientWriters.isEmpty()) {
                        coordinatorId = userId;
                        out.writeUTF("You are the coordinator.");
                        //broadcast to all clients that the coordinator has joined
                        broadcastMessage(userId + " has joined and is now the coordinator.");
                    } else {
                        //current coordinator
                        out.writeUTF("Current coordinator: " + coordinatorId);
                        //broadcast to all clients that a new member has joined
                        broadcastMessage(userId + " has joined and is now a member.");
                    }
                    clientWriters.put(userId, new ClientInfo(out, socket));
                    System.out.println("Client map after adding " + userId + ": " + clientWriters.keySet());
                    broadcastUserList(); //broadcast the updated user list to everyone
                }
                System.out.println(userId + " connected.");

                String message;
                while ((message = in.readUTF()) != null) {
                    //handle private messages
                    if (message.startsWith("PRIVATE:")) {
                        handlePrivateMessage(message);
                        //handles request for member details sent by the coordinator
                    } else if (message.equals("REQUEST_DETAILS")) {
                        handleDetailsRequest();
                        //handles request for userlist
                    } else if (message.equals("REQUEST_USERLIST")) {
                        sendUserList();
                        //handles client disconnecting 
                    } else if (message.equals("QUIT")) {
                        break;
                        //handles broadcast messages
                    } else {
                        broadcastMessage(userId + ": " + message);
                    }
                }
            } catch (IOException e) {
                System.out.println(userId + " disconnected: " + e.getMessage());
            } finally {
                try { //clean up resources when client disconnects
                    if (out != null) {
                        synchronized (clientWriters) {
                            clientWriters.remove(userId);
                            System.out.println("Client map after removing " + userId + ": " + clientWriters.keySet());
                            //checks if the disconnected client was a coordinator 
                            if (userId.equals(coordinatorId)) {
                                //assigns a new coordinator, the first client in the map
                                coordinatorId = clientWriters.isEmpty() ? null : clientWriters.keySet().iterator().next();
                                if (coordinatorId != null) {
                                    //broadcast to all clients of the new coordinator
                                    clientWriters.get(coordinatorId).out.writeUTF("You are now the coordinator.");
                                    broadcastMessage(userId + " has left, " + coordinatorId + " is now the COORDINATOR.");
                                } else {
                                    //broadcast that the client has left
                                    broadcastMessage(userId + " has left.");
                                }
                            } else {
                                broadcastMessage(userId + " has left.");
                            }
                            //broadcast the updated userlist to all clients
                            broadcastUserList();
                        }
                    }
                    //closes the input and output stream and socket if it exists
                    if (in != null) in.close();
                    if (out != null) out.close();
                    if (socket != null) socket.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }

        //method to handle private messages from the client
        private void handlePrivateMessage(String message) throws IOException {
            //logs the private message
            System.out.println("Server received private message: " + message);
            //splits the message
            String[] parts = message.split(":", 4);
            if (parts.length < 4) {
                System.out.println("Invalid private message format: " + message);
                out.writeUTF("Invalid private message format"); //sends the sender
                return;
            }
            String targetUser = parts[1];
            String senderId = parts[2];
            String privateMessage = parts[3];

            DataOutputStream targetWriter;
            synchronized (clientWriters) {
                //logs the target user
                System.out.println("Looking for target user: " + targetUser + " in client map: " + clientWriters.keySet());
                //gets the target user else null
                targetWriter = clientWriters.get(targetUser) != null ? clientWriters.get(targetUser).out : null;
                //if found notifies the sender
                if (targetWriter == null) {
                    System.out.println("Target user not found: " + targetUser);
                    out.writeUTF("User not found: " + targetUser);
                    return;
                }
            }
            //sends private messages to the target user
            try {
                targetWriter.writeUTF("PRIVATE: " + senderId + ": " + privateMessage);
                targetWriter.flush(); //sends the messages immediately
                //logs it
                System.out.println("Sent private message to " + targetUser + ": PRIVATE: " + senderId + ": " + privateMessage);
            } catch (IOException e) {
                System.out.println("Failed to send private message to " + targetUser + ": " + e.getMessage());
                //notifies the sender if any error
                out.writeUTF("Failed to send message to " + targetUser + ": " + e.getMessage());
            }
        }

        //method to handle requests for member details sent by coordinator
        private void handleDetailsRequest() throws IOException {
            StringBuilder details = new StringBuilder("DETAILS:");
            synchronized (clientWriters) {
                //iterates thru all clients in the map and gets the user id, clients socket and adds it to the message.
                for (Map.Entry<String, ClientInfo> entry : clientWriters.entrySet()) {
                    String id = entry.getKey();
                    Socket clientSocket = entry.getValue().socket;
                    details.append(id).append(",")
                           .append(clientSocket.getInetAddress().getHostAddress()).append(",")
                           .append(clientSocket.getPort()).append(";");
                }
            }
            //sends the detail message to the requesting client.
            out.writeUTF(details.toString());
        }

        //method to send the user list to the requesting client
        private void sendUserList() throws IOException {
            synchronized (clientWriters) {
                String userList = "USERLIST:" + String.join(",", clientWriters.keySet());
                System.out.println("Sending user list to " + userId + ": " + userList);
                out.writeUTF(userList);
                out.flush();
            }
        }
    }

    //method to broadcast message to all connected clients
    private static void broadcastMessage(String message) {
        synchronized (clientWriters) {
            //iterates thru all clients
            for (ClientInfo client : clientWriters.values()) {
                try {
                    client.out.writeUTF(message); //sends the message to the client
                } catch (IOException e) { 
                    e.printStackTrace(); //logs any error
                }
            }
        }
    }

    //method to broadcast the user list to all connected clients
    private static void broadcastUserList() {
        synchronized (clientWriters) {
            String userList = "USERLIST:" + String.join(",", clientWriters.keySet());
            //logs the user list to all clients
            System.out.println("Broadcasting user list to all clients: " + userList);
            //iterates thru all clients
            for (ClientInfo client : clientWriters.values()) {
                try {
                    client.out.writeUTF(userList); //sends the user list
                    client.out.flush();
                } catch (IOException e) {
                    System.out.println("Failed to broadcast user list to a client: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        }
    }

    //main method to start the server
    public static void main(String[] args) {
        try {
            //gets the server instance 
            Server server = Server.getInstance();
            server.start(); //starts the server
        } catch (IOException e) {
            e.printStackTrace(); //logs any errors during startup
        }
    }
}