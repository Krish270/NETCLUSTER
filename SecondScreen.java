import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

public class SecondScreen extends JFrame {
    //Declaring componets and client instance as private variables 
    private Client client; //to handle communications
    private JTextArea messageBox; //to display messages
    private JTextField messageField; //text field for entering messages to send
    private JComboBox<String> userComboBox; //drop down menu to select a user
    private JButton sendButton; //send public message button
    private JButton sendPrivateButton; //send private message button

    //constructor for secondscreen and takes client as parameter
    public SecondScreen(Client client) {
        this.client = client; //client instance assigned to client variable
        setTitle("Chat Screen - " + client.getUserId()); //title
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); //closes the window
        setSize(650, 500); //size of the screen
        setLocationRelativeTo(null); //centers the window

        setLayout(new BorderLayout(10, 10));
        
        //gradient background
        JPanel mainPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(0, 0, new Color(70, 130, 180), 0, getHeight(), new Color(135, 206, 250));
                g2d.setPaint(gp);
                g2d.fillRect(0, 0, getWidth(), getHeight());
            }
        }; 
        mainPanel.setLayout(new BorderLayout(15, 15));
        mainPanel.setBorder(new EmptyBorder(15, 15, 15, 15));

        //reusing the messageBox from client instance
        messageBox = client.getMessageBox();
        //customising the appearance
        messageBox.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        messageBox.setBackground(new Color(255, 255, 245));
        messageBox.setForeground(new Color(50, 50, 50));
        messageBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(150, 150, 150), 1, true),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)));
        //scrollbar to scroll thru messages
        JScrollPane messageScrollPane = new JScrollPane(messageBox);
        messageScrollPane.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(70, 130, 180), 2, true),
                "Chat Messages",
                javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION,
                javax.swing.border.TitledBorder.DEFAULT_POSITION,
                new Font("Segoe UI", Font.BOLD, 14),
                new Color(70, 130, 180)));
        mainPanel.add(messageScrollPane, BorderLayout.CENTER);

        JPanel inputPanel = new JPanel();
        inputPanel.setLayout(new BorderLayout(10, 10));
        inputPanel.setOpaque(false);

        //creates the message input field
        messageField = new JTextField();
        messageField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        messageField.setBackground(new Color(255, 255, 245));
        messageField.setForeground(new Color(50, 50, 50));
        messageField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(150, 150, 150), 1, true),
                BorderFactory.createEmptyBorder(5, 5, 5, 5)));
        inputPanel.add(messageField, BorderLayout.CENTER);

        //panel for control buttons and dropdowns
        JPanel controlPanel = new JPanel();
        controlPanel.setLayout(new GridLayout(2, 1, 10, 10));
        controlPanel.setOpaque(false);

        //send button for broadcast messages
        sendButton = new JButton("Send");
        sendButton.setFont(new Font("Segoe UI", Font.BOLD, 14));
        sendButton.setBackground(new Color(60, 179, 113));
        sendButton.setForeground(Color.WHITE);
        sendButton.setFocusPainted(false);
        sendButton.setBorder(BorderFactory.createLineBorder(new Color(50, 150, 90), 2, true));
        controlPanel.add(sendButton);

        //panel for private message dropdown and button
        JPanel privatePanel = new JPanel(new BorderLayout(10, 10));
        privatePanel.setOpaque(false);
        //selects the user
        userComboBox = new JComboBox<>();
        userComboBox.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        userComboBox.setBackground(new Color(255, 255, 245));
        userComboBox.setForeground(new Color(50, 50, 50));
        privatePanel.add(userComboBox, BorderLayout.CENTER);
        //creates the send private button
        sendPrivateButton = new JButton("Send Private");
        sendPrivateButton.setFont(new Font("Segoe UI", Font.BOLD, 14));
        sendPrivateButton.setBackground(new Color(70, 130, 180));
        sendPrivateButton.setForeground(Color.WHITE);
        sendPrivateButton.setFocusPainted(false);
        sendPrivateButton.setBorder(BorderFactory.createLineBorder(new Color(50, 110, 160), 2, true));
        privatePanel.add(sendPrivateButton, BorderLayout.EAST);
        controlPanel.add(privatePanel);

        //adding the panels to the screen
        inputPanel.add(controlPanel, BorderLayout.EAST);

        mainPanel.add(inputPanel, BorderLayout.SOUTH);

        add(mainPanel, BorderLayout.CENTER);

        //handles incoming messages
        client.addMessageListener(new Client.MessageListener() {
            @Override
            public void onMessageReceived(String message) {
                messageBox.append(message); //add the message to the message area
                messageBox.setCaretPosition(messageBox.getDocument().getLength());
            }

            //updates the dropdown by handling user lists
            @Override   
            public void onUserListUpdated(String[] users) {
                //logs the user list for debugging
                System.out.println("SecondScreen updating dropdown for " + client.getUserId() + ": " + String.join(", ", users));
                SwingUtilities.invokeLater(() -> {
                    userComboBox.removeAllItems();
                    //adds each user to the dropdown except current user and empty strings
                    for (String user : users) {
                        if (!user.equals(client.getUserId()) && !user.isEmpty()) {
                            userComboBox.addItem(user);
                        }
                    }
                });
            }
        });

        // Request the user list from the server when SecondScreen is created
        client.requestUserList();

        //action listener to send button 
        sendButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String message = messageField.getText().trim();
                //checks if message is not empty
                if (!message.isEmpty()) {
                    client.sendMessage(message); //sends the message as broadcast
                    messageField.setText(""); //clears the text field
                }
            }
        });

        //action listener for send button to accept "ENTER" as an alternative.
        messageField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    sendButton.doClick();
                }
            }
        });

        //action listener for send private button
        sendPrivateButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                //gets the message and the selected user
                String message = messageField.getText().trim();
                String targetUser = (String) userComboBox.getSelectedItem();
                //checks if both are selected
                if (!message.isEmpty() && targetUser != null) {
                    client.sendPrivateMessage(targetUser, message); //sends the message to that user
                    messageField.setText(""); //clears the text field
                } else {
                    //error message if either are missing
                    messageBox.append("Please select a user and enter a message to send a private message.\n");
                }
            }
        });
    }
}