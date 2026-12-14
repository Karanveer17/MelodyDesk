package com.musicplaylist.dao;

import com.musicplaylist.database.DBConnection;
import com.musicplaylist.model.User;

import java.sql.*;

public class UserDAO {

    public boolean hasAnyUsers() throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM users");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() && rs.getInt(1) > 0;
        }
    }

    public UserCredentials findByUsername(String username) throws SQLException {
        String sql = "SELECT id, username, display_name, password_hash, salt FROM users WHERE LOWER(username) = LOWER(?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new UserCredentials(
                            new User(rs.getInt(1), rs.getString(2), rs.getString(3)),
                            rs.getString(4),
                            rs.getString(5)
                    );
                }
            }
        }
        return null;
    }

    public boolean usernameExists(String username) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT 1 FROM users WHERE LOWER(username) = LOWER(?)")) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public User createUser(String username, String displayName, String passwordHash, String salt) throws SQLException {
        String sql = "INSERT INTO users(username, display_name, password_hash, salt) VALUES(?, ?, ?, ?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username.trim());
            ps.setString(2, displayName.trim());
            ps.setString(3, passwordHash);
            ps.setString(4, salt);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return new User(rs.getInt(1), username.trim(), displayName.trim());
                }
            }
        }
        return null;
    }

    public record UserCredentials(User user, String passwordHash, String salt) {
    }
}
