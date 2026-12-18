package com.campusconnect;

import java.io.*;
import java.net.*;
import java.sql.SQLException;
import java.util.Set;
import java.util.concurrent.*;

public class ChatServer {
    private static final int PORT = 5050;
    private static final Set<ClientHandler> CLIENTS = ConcurrentHashMap.newKeySet();

    public static void main(String[] args) {
        try {
            Database.initialize();
            try (ServerSocket server = new ServerSocket(PORT)) {
                System.out.println("CampusConnect server running on port " + PORT);
                while (true) {
                    Socket socket = server.accept();
                    socket.setKeepAlive(true);
                    ClientHandler handler = new ClientHandler(socket);
                    CLIENTS.add(handler);
                    new Thread(handler, "client-" + socket.getPort()).start();
                }
            }
        } catch (IOException | SQLException e) {
            System.err.println("Server could not start: " + e.getMessage());
        }
    }

    private static void broadcast(String line) {
        for (ClientHandler client : CLIENTS) client.send(line);
    }

    private static class ClientHandler implements Runnable {
        private final Socket socket;
        private DataInputStream in;
        private DataOutputStream out;
        private String username;
        private boolean authenticated = false;

        ClientHandler(Socket socket) { this.socket = socket; }

        @Override public void run() {
            try (Socket ignored = socket) {
                in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
                out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
                send("INFO|Connected to CampusConnect");
                while (true) {
                    String line = in.readUTF();
                    String[] parts = line.split("\\|", 3);
                    String command = parts[0];
                    if ("REGISTER".equals(command) && parts.length == 3) {
                        if (!validUsername(parts[1]) || parts[2].length() < 6) send("ERROR|Use a 3-20 character username and password of at least 6 characters.");
                        else send(Database.register(parts[1], parts[2]) ? "OK|Registration successful. Please log in." : "ERROR|Username already exists.");
                    } else if ("LOGIN".equals(command) && parts.length == 3) {
                        if (authenticated) { send("ERROR|Already logged in."); continue; }
                        if (Database.authenticate(parts[1], parts[2])) {
                            username = parts[1]; authenticated = true;
                            send("LOGIN_OK|" + username);
                            send("HISTORY|" + Database.history(50).replace("\n", "¶"));
                            broadcast("SYSTEM|" + username + " joined the chat.");
                        } else send("ERROR|Incorrect username or password.");
                    } else if ("MESSAGE".equals(command) && parts.length >= 2) {
                        if (!authenticated) { send("ERROR|Please log in first."); continue; }
                        String message = line.substring("MESSAGE|".length()).trim();
                        if (message.isEmpty() || message.length() > 500) { send("ERROR|Message must contain 1-500 characters."); continue; }
                        Database.saveMessage(username, message);
                        broadcast("CHAT|" + username + "|" + message);
                    } else if ("LOGOUT".equals(command)) {
                        break;
                    } else send("ERROR|Unknown or malformed command.");
                }
            } catch (EOFException ignored) {
            } catch (Exception e) {
                System.err.println("Client connection ended: " + e.getMessage());
            } finally {
                CLIENTS.remove(this);
                if (authenticated) broadcast("SYSTEM|" + username + " left the chat.");
            }
        }

        synchronized void send(String line) {
            try { if (out != null) { out.writeUTF(line); out.flush(); } }
            catch (IOException e) { try { socket.close(); } catch (IOException ignored) {} }
        }

        private boolean validUsername(String value) {
            return value.matches("[A-Za-z0-9_]{3,20}");
        }
    }
}
