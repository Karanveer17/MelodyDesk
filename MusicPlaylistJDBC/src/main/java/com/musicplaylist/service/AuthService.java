package com.musicplaylist.service;

import com.musicplaylist.dao.UserDAO;
import com.musicplaylist.model.User;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.HexFormat;

public class AuthService {

    private final UserDAO userDAO;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService() {
        this.userDAO = new UserDAO();
    }

    public AuthService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    public void ensureDefaultDemoUser() {
        try {
            if (!userDAO.hasAnyUsers()) {
                register("demo", "Demo Listener", "demo123");
            }
        } catch (Exception ignored) {
        }
    }

    public User login(String username, String password) throws SQLException {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Please enter your username.");
        }
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Please enter your password.");
        }

        UserDAO.UserCredentials creds = userDAO.findByUsername(username);
        if (creds == null) {
            throw new IllegalArgumentException("Invalid username or password.");
        }

        String candidateHash = hashPassword(password, creds.salt());
        if (!constantTimeEquals(candidateHash, creds.passwordHash())) {
            throw new IllegalArgumentException("Invalid username or password.");
        }

        return creds.user();
    }

    public User register(String username, String displayName, String password) throws SQLException {
        if (username == null || username.trim().length() < 3) {
            throw new IllegalArgumentException("Username must be at least 3 characters.");
        }
        String cleanUser = username.trim();
        if (!cleanUser.matches("[a-zA-Z0-9_.-]+")) {
            throw new IllegalArgumentException("Username may only contain letters, numbers, '.', '-', or '_'.");
        }
        if (password == null || password.length() < 4) {
            throw new IllegalArgumentException("Password must be at least 4 characters.");
        }
        String cleanDisplay = (displayName == null || displayName.isBlank()) ? cleanUser : displayName.trim();

        if (userDAO.usernameExists(cleanUser)) {
            throw new IllegalArgumentException("Username '" + cleanUser + "' is already taken.");
        }

        String salt = generateSalt();
        String hash = hashPassword(password, salt);
        return userDAO.createUser(cleanUser, cleanDisplay, hash, salt);
    }

    private String generateSalt() {
        byte[] bytes = new byte[16];
        secureRandom.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private String hashPassword(String password, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest((salt + ":" + password).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    private boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null || a.length() != b.length()) {
            return false;
        }
        int diff = 0;
        for (int i = 0; i < a.length(); i++) {
            diff |= a.charAt(i) ^ b.charAt(i);
        }
        return diff == 0;
    }
}
