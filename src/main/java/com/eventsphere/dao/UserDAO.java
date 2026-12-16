package com.eventsphere.dao;

import com.eventsphere.model.User;
import com.eventsphere.security.PasswordVerifier;
import com.eventsphere.util.DBUtil;
import com.eventsphere.util.TokenUtil;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

public class UserDAO {

    private String tableForRole(User.Role role) {
        return switch (role) {
            case ADMIN -> "admin_users";
            case HOST -> "host_users";
            case CUSTOMER -> "customer_users";
        };
    }

    public Optional<User> authenticate(String emailOrName, String plainPassword, User.Role role) throws SQLException {
        String table = tableForRole(role);
        String sql = "SELECT id, full_name, email, password_hash, created_at FROM " + table +
                " WHERE LOWER(email) = LOWER(?) OR LOWER(full_name) = LOWER(?) LIMIT 1";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, emailOrName.trim());
            ps.setString(2, emailOrName.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String hash = rs.getString("password_hash");
                    if (PasswordVerifier.verify(plainPassword, hash)) {
                        return Optional.of(mapUser(rs, role));
                    }
                }
            }
        }
        return Optional.empty();
    }

    public User registerCustomer(String username, String email, String fullName, String phone, String plainPassword) throws SQLException {
        String sql = "INSERT INTO customer_users (full_name, email, password_hash) VALUES (?, ?, ?) RETURNING id, full_name, email, password_hash, created_at";
        String hash = PasswordVerifier.hash(plainPassword);
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName.trim());
            ps.setString(2, email.trim());
            ps.setString(3, hash);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapUser(rs, User.Role.CUSTOMER);
                }
            }
        }
        throw new SQLException("Failed to register customer.");
    }

    public User createUser(User user, String plainPassword) throws SQLException {
        String table = tableForRole(user.getRole());
        String hash = PasswordVerifier.hash(plainPassword);
        String sql = "INSERT INTO " + table + " (full_name, email, password_hash) VALUES (?, ?, ?) RETURNING id, full_name, email, password_hash, created_at";

        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getFullName().trim());
            ps.setString(2, user.getEmail().trim());
            ps.setString(3, hash);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapUser(rs, user.getRole());
                }
            }
        }
        throw new SQLException("Failed to create user in " + table);
    }

    public List<User> findAllByRole(User.Role role) throws SQLException {
        String table = tableForRole(role);
        String sql = "SELECT id, full_name, email, password_hash, created_at FROM " + table + " ORDER BY id DESC";
        List<User> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapUser(rs, role));
            }
        }
        return list;
    }

    public void setActive(User.Role role, int userId, boolean active) throws SQLException {
        // Real schema does not have an 'active' column on user tables; no-op for schema compatibility
    }

    public void updateProfile(User user, String newPlainPassword) throws SQLException {
        String table = tableForRole(user.getRole());
        if (newPlainPassword != null && !newPlainPassword.isBlank()) {
            String sql = "UPDATE " + table + " SET full_name = ?, email = ?, password_hash = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
            try (Connection conn = DBUtil.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, user.getFullName().trim());
                ps.setString(2, user.getEmail().trim());
                ps.setString(3, PasswordVerifier.hash(newPlainPassword));
                ps.setInt(4, user.getId());
                ps.executeUpdate();
            }
        } else {
            String sql = "UPDATE " + table + " SET full_name = ?, email = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
            try (Connection conn = DBUtil.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, user.getFullName().trim());
                ps.setString(2, user.getEmail().trim());
                ps.setInt(3, user.getId());
                ps.executeUpdate();
            }
        }
    }

    public String createPasswordResetToken(String email, User.Role role) throws SQLException {
        String rawToken = TokenUtil.generateToken();
        String tokenHash = sha256(rawToken);
        String sql = "INSERT INTO password_resets (email, role, token_hash, expires_at) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email.trim());
            ps.setString(2, role.name());
            ps.setString(3, tokenHash);
            ps.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now().plusHours(2)));
            ps.executeUpdate();
        }
        return rawToken;
    }

    public boolean resetPasswordWithToken(String rawToken, String newPlainPassword) throws SQLException {
        String tokenHash = sha256(rawToken.trim());
        String findSql = "SELECT id, email, role FROM password_resets WHERE token_hash = ? AND used = FALSE AND expires_at > CURRENT_TIMESTAMP LIMIT 1";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(findSql)) {
            ps.setString(1, tokenHash);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return false;
                int resetId = rs.getInt("id");
                String email = rs.getString("email");
                User.Role role = User.Role.valueOf(rs.getString("role").toUpperCase());
                String table = tableForRole(role);
                String hash = PasswordVerifier.hash(newPlainPassword);
                try (PreparedStatement ups = conn.prepareStatement("UPDATE " + table + " SET password_hash = ?, updated_at = CURRENT_TIMESTAMP WHERE LOWER(email) = LOWER(?)")) {
                    ups.setString(1, hash);
                    ups.setString(2, email);
                    ups.executeUpdate();
                }
                try (PreparedStatement mps = conn.prepareStatement("UPDATE password_resets SET used = TRUE WHERE id = ?")) {
                    mps.setInt(1, resetId);
                    mps.executeUpdate();
                }
                return true;
            }
        }
    }

    private String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return input;
        }
    }

    private User mapUser(ResultSet rs, User.Role role) throws SQLException {
        User u = new User();
        u.setId(rs.getInt("id"));
        String email = rs.getString("email");
        u.setEmail(email);
        u.setUsername(email);
        u.setFullName(rs.getString("full_name"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setRole(role);
        u.setActive(true);
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) u.setCreatedAt(ts.toLocalDateTime());
        return u;
    }
}
