import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.UUID;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

//Login window
public class LoginScreen extends JFrame {
    private JTextField urlField; //adding textfields
    private JTextField portField;
    private JTextField userIdField;
    private JButton loginButton;
    private JTextArea messageBox;

    public LoginScreen() {
        setTitle("NETCLUSTER"); //name of our program
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); //closes application when window is closed
        setSize(450, 400); 
        setLocationRelativeTo(null); //centers the window

        //10 pix gaps
        setLayout(new BorderLayout(10, 10));

        //gradient background
        JPanel mainPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;
                //anti-aliasing for smootherw ligting 
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                //dark blue to light blue colour
                GradientPaint gp = new GradientPaint(0, 0, new Color(70, 130, 180), 0, getHeight(), new Color(135, 206, 250));
                g2d.setPaint(gp);
                g2d.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        //15 pix gaps
        mainPanel.setLayout(new BorderLayout(15, 15));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        //panel for loggin form
        JPanel loginPanel = new JPanel();
        loginPanel.setLayout(new GridBagLayout());
        loginPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);

        //makes the server url label
        JLabel urlLabel = new JLabel("Server URL:");
        urlLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        urlLabel.setForeground(new Color(255, 255, 255));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.EAST;
        loginPanel.add(urlLabel, gbc);

        //creates the url text field
        urlField = new JTextField("localhost", 15);
        urlField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        urlField.setBackground(new Color(255, 255, 245));
        urlField.setForeground(new Color(50, 50, 50));
        urlField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(150, 150, 150), 1, true),
                BorderFactory.createEmptyBorder(5, 5, 5, 5)));
        gbc.gridx = 1;
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        loginPanel.add(urlField, gbc);

        //port label
        JLabel portLabel = new JLabel("Port:");
        portLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        portLabel.setForeground(new Color(255, 255, 255));
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.anchor = GridBagConstraints.EAST;
        loginPanel.add(portLabel, gbc);

        //port text field
        portField = new JTextField("5050", 15);
        portField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        portField.setBackground(new Color(255, 255, 245));
        portField.setForeground(new Color(50, 50, 50));
        portField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(150, 150, 150), 1, true),
                BorderFactory.createEmptyBorder(5, 5, 5, 5)));
        gbc.gridx = 1;
        gbc.gridy = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        loginPanel.add(portField, gbc);

        //User ID label
        JLabel userIdLabel = new JLabel("User ID:");
        userIdLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        userIdLabel.setForeground(new Color(255, 255, 255));
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.anchor = GridBagConstraints.EAST;
        loginPanel.add(userIdLabel, gbc);

        //user ID field
        userIdField = new JTextField(15);
        userIdField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        userIdField.setBackground(new Color(255, 255, 245));
        userIdField.setForeground(new Color(50, 50, 50));
        userIdField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(150, 150, 150), 1, true),
                BorderFactory.createEmptyBorder(5, 5, 5, 5)));
        gbc.gridx = 1;
        gbc.gridy = 2;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        //Assigning user random id
        String uniqueIdentifier=UUID.randomUUID().toString();
        userIdField.setText(uniqueIdentifier);
        loginPanel.add(userIdField, gbc);
        //Making sure ID field cannot be over written
        userIdField.setEditable(false);

        //login button
        loginButton = new JButton("Login");
        loginButton.setFont(new Font("Segoe UI", Font.BOLD, 14));
        loginButton.setBackground(new Color(60, 179, 113));
        loginButton.setForeground(Color.WHITE);
        loginButton.setFocusPainted(false);
        loginButton.setBorder(BorderFactory.createLineBorder(new Color(50, 150, 90), 2, true));
        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.CENTER;
        loginPanel.add(loginButton, gbc);

        //centers the main panel
        mainPanel.add(loginPanel, BorderLayout.CENTER);

        messageBox = new JTextArea();
        messageBox.setEditable(false); //makes it read only
        messageBox.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        messageBox.setLineWrap(true);
        messageBox.setWrapStyleWord(true);
        messageBox.setBackground(new Color(255, 255, 245));
        messageBox.setForeground(new Color(50, 50, 50));
        messageBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(150, 150, 150), 1, true),
                BorderFactory.createEmptyBorder(5, 5, 5, 5)));
        //scroll bar to scroll thru messages
        JScrollPane messageScrollPane = new JScrollPane(messageBox);
        messageScrollPane.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(70, 130, 180), 2, true),
                "Messages",
                javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION,
                javax.swing.border.TitledBorder.DEFAULT_POSITION,
                new Font("Segoe UI", Font.BOLD, 14),
                new Color(70, 130, 180)));
        messageScrollPane.setPreferredSize(new Dimension(430, 100));
        mainPanel.add(messageScrollPane, BorderLayout.SOUTH);

        add(mainPanel, BorderLayout.CENTER);

        //action listener to handle login attempts
        loginButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                //gets the values from the text fields and trims them
                String serverAddress = urlField.getText().trim();
                String portStr = portField.getText().trim();
                String userId = userIdField.getText().trim();

                //validates server url
                if (serverAddress.isEmpty()) {
                    messageBox.append("Please enter the server URL.\n");
                    return;
                }
                //validates port no.
                if (portStr.isEmpty()) {
                    messageBox.append("Please enter the port number.\n");
                    return;
                }
                //validates user id
                if (userId.isEmpty()) {
                    messageBox.append("Please enter a User ID.\n");
                    return;
                }

                int port; //handles invalid input for port no.
                try {
                    port = Integer.parseInt(portStr);
                } catch (NumberFormatException ex) {
                    messageBox.append("Invalid port number: " + portStr + "\n");
                    return;
                }
                //attempts to connect to the server and creates client instance
                try { 
                    Client client = new Client(serverAddress, port, userId, messageBox);
                    //create and display second screen for chat window
                    SecondScreen secondScreen = new SecondScreen(client);
                    secondScreen.setVisible(true);
                    dispose(); //closes the window
                } catch (Exception ex) {
                    messageBox.append("Failed to connect to the server: " + ex.getMessage() + "\n"); //error message if connection fails
                    ex.printStackTrace();
                }
            }
        });
    }
    //launches the app
    public static void main(String[] args) {
        //EDT for thread safety
        SwingUtilities.invokeLater(() -> {
            new LoginScreen().setVisible(true); //create and show the login screen
        });
    }
}