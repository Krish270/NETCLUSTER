import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Timer;
import java.util.TimerTask;

import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

//Client class to handle communications with the server 
public class Client {
    //Instance varaibles for managing connection
    private Socket socket; //socket to connect to server
    private DataInputStream input; //to recieve messages
    private DataOutputStream output; //to send messages
    private String userId; //unique user id for all clients
    private JTextArea messageBox; //text area to display messages
    private boolean isCoordinator = false; //boolean to check if the client is the coordinator
    private Timer coordinatorTimer; //timer for coordinator tasks
    private String serverAddress; //server address
    private int port; //port no.
    private List<MessageListener> listeners = new ArrayList<>(); //list of listeners for message events

    //interface to handle listeners, messages and user list updates
    public interface MessageListener {
        void onMessageReceived(String message);
        void onUserListUpdated(String[] users);
    }

    //Constructor to initialise the client with server details
    public Client(String serverAddress, int port, String userId, JTextArea messageBox) {
        //stores the server address, port number, user id, reference to the message box and then attempts to connect to the server
        this.serverAddress = serverAddress;
        this.port = port;
        this.userId = userId;
        this.messageBox = messageBox;
        connect();
    }

    //method to connect to the server
    private void connect() {
        //loop until a connection is established
        while (true) {
            try {
                //create a new socket to connect to the server 
                socket = new Socket(serverAddress, port);
                input = new DataInputStream(socket.getInputStream());
                output = new DataOutputStream(socket.getOutputStream());
                //sends user id to server as first message
                output.writeUTF(userId);
                output.flush();
                //starts a new thread to listen for incoming messages
                new Thread(this::listenForMessages).start();
                break; //exit the loop on successful connection
            } catch (IOException e) {
                //if failed then retry after 5 secs
                SwingUtilities.invokeLater(() -> messageBox.append("Failed to connect. Retrying in 5 seconds...\n"));
                try {
                    Thread.sleep(5000);
                } catch (InterruptedException ie) {
                    ie.printStackTrace(); //logs any error
                }
            }
        }
    }

    //method to listen for new messages from the server
    private void listenForMessages() {
        //infinite loop to continuosly read the messages 
        while (true) {
            try {
                //reads the message from server
                String message = input.readUTF();
                System.out.println("Client " + userId + " received: " + message);
                //handle user list updates
                if (message.startsWith("USERLIST:")) {
                    //extracts and splits the user list
                    String[] users = message.substring(9).split(",");
                    System.out.println("Client " + userId + " updating user list: " + String.join(", ", users));
                    for (MessageListener listener : listeners) {
                        listener.onUserListUpdated(users); //tells all listeners of the updated user list
                    }
                }
                //handles coordinator status updates 
                else if (message.equals("You are the coordinator.") || message.equals("You are now the coordinator.")) {
                    isCoordinator = true; //sets the flag to true
                    startCoordinatorTasks();
                    for (MessageListener listener : listeners) {
                        listener.onMessageReceived(message + "\n");
                    }
                }
                //handles member details response
                else if (message.startsWith("DETAILS:")) {
                    //gets details and tells the listeners
                    for (MessageListener listener : listeners) {
                        listener.onMessageReceived("Member Details: " + message.substring(8) + "\n");
                    }
                } 
                //handles error messages from the server
                else if (message.startsWith("ERROR:")) {
                    for (MessageListener listener : listeners) {
                        listener.onMessageReceived(message + "\n");
                    }
                    break;
                } 
                //handles server shutdown and stops listening
                else if (message.equals("SERVER_SHUTDOWN")) {
                    for (MessageListener listener : listeners) {
                        listener.onMessageReceived("Server has shut down.\n");
                    }
                    break;
                } 
                //all other messages handling
                else {
                    for (MessageListener listener : listeners) {
                        listener.onMessageReceived(message + "\n");
                    }
                }
                //if disconnected attempts to reconnect 
            } catch (IOException e) {
                for (MessageListener listener : listeners) {
                    listener.onMessageReceived("Disconnected from server. Reconnecting...\n");
                }
                reconnect();
            }
        }
    }
    
    //method to start periodic tasks if the client is the coordinator
    private void startCoordinatorTasks() {
        //avoid duplicates
        if (coordinatorTimer != null) {
            coordinatorTimer.cancel();
        }
        coordinatorTimer = new Timer();
        //schedules a task to run every 20 secs.
        coordinatorTimer.schedule(new TimerTask() {
            @Override
            public void run() {
                //checks if the client is still the coordinator and requests the updated user list
                if (isCoordinator) {
                    requestMemberDetails();
                }
            }
        }, 0, 20000);
    }

    //method to reconnect to the server if disconnected
    private void reconnect() {
        try {
            //closes the current socket if still exists
            if (socket != null) socket.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
        connect();
    }
    //method to send a broadcast message to the server
    public void sendMessage(String message) {
        try {
            output.writeUTF(message);
            output.flush();
        } catch (IOException e) {
            for (MessageListener listener : listeners) {
                listener.onMessageReceived("Error sending message: " + e.getMessage() + "\n");
            }
        }
    }

    //method to send a private message to a target client
    public void sendPrivateMessage(String targetUser, String message) {
        try {
            String privateMessage = "PRIVATE:" + targetUser + ":" + userId + ":" + message;
            System.out.println("Client " + userId + " sending private message: " + privateMessage);
            output.writeUTF(privateMessage);
            output.flush();
            for (MessageListener listener : listeners) {
                listener.onMessageReceived("To " + targetUser + ": " + message + "\n");
            }
        } catch (IOException e) {
            for (MessageListener listener : listeners) {
                listener.onMessageReceived("Error sending private message: " + e.getMessage() + "\n");
            }
        }
    }

    //method to request member details from server
    public void requestMemberDetails() {
        sendMessage("REQUEST_DETAILS");
    }

    //method to request user list from server
    public void requestUserList() {
        sendMessage("REQUEST_USERLIST");
    }

    //method to add message listener to the client
    public void addMessageListener(MessageListener listener) {
        listeners.add(listener);
    }

    //method to get user id
    public String getUserId() {
        return userId;
    }

    //method to get messagebox
    public JTextArea getMessageBox() {
        return messageBox;
    }

    //method to disconnect the client from server
    public void disconnect() {
        try {
            if (coordinatorTimer != null) {
                //cancels the timer if it exists
                coordinatorTimer.cancel();
            }
            sendMessage("QUIT");
            socket.close(); //close the socket and log any errors
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}