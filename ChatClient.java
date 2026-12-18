package com.campusconnect;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.Socket;

public class ChatClient extends JFrame {
    private final JTextField hostField = new JTextField("localhost", 10);
    private final JTextField usernameField = new JTextField(12);
    private final JPasswordField passwordField = new JPasswordField(12);
    private final JTextArea chatArea = new JTextArea();
    private final JTextField messageField = new JTextField();
    private final JButton loginButton = new JButton("Login");
    private final JButton registerButton = new JButton("Register");
    private final JButton sendButton = new JButton("Send");
    private Socket socket;
    private DataInputStream in;
    private DataOutputStream out;
    private volatile boolean loggedIn = false;

    public ChatClient() {
        super("CampusConnect - Student Chat");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(720, 520);
        setLocationRelativeTo(null);
        buildUI();
        setConnectionControls(true);
    }

    private void buildUI() {
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Server:")); top.add(hostField);
        top.add(new JLabel("Username:")); top.add(usernameField);
        top.add(new JLabel("Password:")); top.add(passwordField);
        top.add(loginButton); top.add(registerButton);
        chatArea.setEditable(false); chatArea.setLineWrap(true); chatArea.setWrapStyleWord(true);
        JScrollPane scroll = new JScrollPane(chatArea);
        JPanel bottom = new JPanel(new BorderLayout(8, 8));
        bottom.setBorder(BorderFactory.createEmptyBorder(8,8,8,8));
        bottom.add(messageField, BorderLayout.CENTER); bottom.add(sendButton, BorderLayout.EAST);
        add(top, BorderLayout.NORTH); add(scroll, BorderLayout.CENTER); add(bottom, BorderLayout.SOUTH);
        loginButton.addActionListener(e -> connectAndLogin());
        registerButton.addActionListener(e -> register());
        sendButton.addActionListener(e -> sendMessage());
        messageField.addActionListener(e -> sendMessage());
        addWindowListener(new WindowAdapter() { @Override public void windowClosing(WindowEvent e) { disconnect(); } });
    }

    private void connect() throws IOException {
        if (socket == null || socket.isClosed()) {
            socket = new Socket(hostField.getText().trim(), 5050);
            socket.setSoTimeout(10000);
            in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
            String greeting = in.readUTF();
            append(greeting.replace("INFO|", ""));
            socket.setSoTimeout(0);
            Thread listener = new Thread(this::listen, "server-listener");
            listener.setDaemon(true); listener.start();
        }
    }

    private void register() {
        String user = usernameField.getText().trim();
        String pass = new String(passwordField.getPassword());
        if (user.isBlank() || pass.isBlank()) { append("Enter a username and password first."); return; }
        try {
            connect();
            sendRaw("REGISTER|" + user + "|" + pass);
            append("Registration request sent. Check the server response.");
        } catch (IOException e) { append("Cannot connect to server: " + e.getMessage()); }
    }

    private void connectAndLogin() {
        String user = usernameField.getText().trim();
        String pass = new String(passwordField.getPassword());
        if (user.isBlank() || pass.isBlank()) { append("Enter a username and password first."); return; }
        try {
            connect();
            sendRaw("LOGIN|" + user + "|" + pass);
        } catch (IOException e) { append("Cannot connect to server. Start the server first. " + e.getMessage()); }
    }

    private synchronized void sendRaw(String line) throws IOException {
        out.writeUTF(line); out.flush();
    }

    private void sendMessage() {
        if (!loggedIn) { append("Please log in before sending messages."); return; }
        String message = messageField.getText().trim();
        if (message.isEmpty()) return;
        try { sendRaw("MESSAGE|" + message); messageField.setText(""); }
        catch (IOException e) { append("Message could not be sent: " + e.getMessage()); }
    }

    private void listen() {
        try {
            while (socket != null && !socket.isClosed()) {
                String line = in.readUTF();
                SwingUtilities.invokeLater(() -> handleServerMessage(line));
            }
        } catch (IOException e) {
            if (isDisplayable()) SwingUtilities.invokeLater(() -> {
                loggedIn = false; setConnectionControls(true);
                append("Disconnected from server. Check that the server is running.");
            });
        }
    }

    private void handleServerMessage(String line) {
        String[] p = line.split("\\|", 3);
        switch (p[0]) {
            case "LOGIN_OK" -> { loggedIn = true; setConnectionControls(false); append("Logged in as " + (p.length > 1 ? p[1] : "")); }
            case "CHAT" -> append((p.length > 1 ? p[1] : "Someone") + ": " + (p.length > 2 ? p[2] : ""));
            case "SYSTEM" -> append("[SYSTEM] " + (p.length > 1 ? p[1] : ""));
            case "HISTORY" -> {
                if (p.length > 1 && !p[1].isBlank()) {
                    append("--- Recent chat history ---");
                    for (String row : p[1].split("¶")) append(row);
                    append("--- End of history ---");
                }
            }
            case "ERROR" -> append("[ERROR] " + (p.length > 1 ? p[1] : "Unknown error"));
            case "OK" -> append("[SERVER] " + (p.length > 1 ? p[1] : "Success"));
            case "INFO" -> append("[SERVER] " + (p.length > 1 ? p[1] : ""));
            default -> append(line);
        }
    }

    private void append(String text) {
        chatArea.append(text + "\n");
        chatArea.setCaretPosition(chatArea.getDocument().getLength());
    }

    private void setConnectionControls(boolean enabled) {
        loginButton.setEnabled(enabled); registerButton.setEnabled(enabled);
        hostField.setEnabled(enabled); usernameField.setEnabled(enabled); passwordField.setEnabled(enabled);
        sendButton.setEnabled(!enabled); messageField.setEnabled(!enabled);
    }

    private void disconnect() {
        try { if (out != null) sendRaw("LOGOUT"); } catch (IOException ignored) {}
        try { if (socket != null) socket.close(); } catch (IOException ignored) {}
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ChatClient().setVisible(true));
    }
}
