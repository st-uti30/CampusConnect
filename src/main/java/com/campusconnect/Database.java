package com.campusconnect;

import java.sql.*;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public final class Database {
    private static final String URL = "jdbc:sqlite:campusconnect.db";
    private Database() {}

    public static void initialize() throws SQLException {
        try (Connection c = DriverManager.getConnection(URL); Statement s = c.createStatement()) {
            s.executeUpdate("PRAGMA journal_mode=WAL");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS users (username TEXT PRIMARY KEY, salt TEXT NOT NULL, password_hash TEXT NOT NULL, created_at TEXT DEFAULT CURRENT_TIMESTAMP)");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS messages (id INTEGER PRIMARY KEY AUTOINCREMENT, username TEXT NOT NULL, message TEXT NOT NULL, sent_at TEXT DEFAULT CURRENT_TIMESTAMP)");
        }
    }

    public static boolean register(String username, String password) throws Exception {
        byte[] salt = new byte[16]; new SecureRandom().nextBytes(salt);
        String saltText = Base64.getEncoder().encodeToString(salt);
        String hash = hash(password, salt);
        try (Connection c = DriverManager.getConnection(URL);
             PreparedStatement p = c.prepareStatement("INSERT INTO users(username,salt,password_hash) VALUES(?,?,?)")) {
            p.setString(1, username); p.setString(2, saltText); p.setString(3, hash);
            p.executeUpdate(); return true;
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().toLowerCase().contains("unique")) return false;
            throw e;
        }
    }

    public static boolean authenticate(String username, String password) throws Exception {
        try (Connection c = DriverManager.getConnection(URL);
             PreparedStatement p = c.prepareStatement("SELECT salt,password_hash FROM users WHERE username=?")) {
            p.setString(1, username);
            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) return false;
                byte[] salt = Base64.getDecoder().decode(r.getString(1));
                return MessageDigest.isEqual(hash(password, salt).getBytes(), r.getString(2).getBytes());
            }
        }
    }

    private static String hash(String password, byte[] salt) throws Exception {
        var spec = new javax.crypto.spec.PBEKeySpec(password.toCharArray(), salt, 120000, 256);
        byte[] result = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        spec.clearPassword();
        return Base64.getEncoder().encodeToString(result);
    }

    public static void saveMessage(String username, String message) throws SQLException {
        try (Connection c = DriverManager.getConnection(URL);
             PreparedStatement p = c.prepareStatement("INSERT INTO messages(username,message) VALUES(?,?)")) {
            p.setString(1, username); p.setString(2, message); p.executeUpdate();
        }
    }

    public static String history(int limit) throws SQLException {
        StringBuilder out = new StringBuilder();
        try (Connection c = DriverManager.getConnection(URL);
             PreparedStatement p = c.prepareStatement("SELECT username,message,sent_at FROM messages ORDER BY id DESC LIMIT ?")) {
            p.setInt(1, limit);
            try (ResultSet r = p.executeQuery()) {
                java.util.ArrayList<String> rows = new java.util.ArrayList<>();
                while (r.next()) rows.add(r.getString(3) + "  " + r.getString(1) + ": " + r.getString(2));
                for (int i = rows.size()-1; i >= 0; i--) out.append(rows.get(i)).append("\n");
            }
        }
        return out.toString();
    }
}
