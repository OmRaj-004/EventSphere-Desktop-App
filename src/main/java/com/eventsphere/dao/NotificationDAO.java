package com.eventsphere.dao;

import com.eventsphere.model.Notification;
import com.eventsphere.util.DBUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class NotificationDAO {

    public void create(int userId, String role, String title, String message) throws SQLException {
        String sql = "INSERT INTO notifications (user_id, user_role, title, body) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, role);
            ps.setString(3, title);
            ps.setString(4, message);
            ps.executeUpdate();
        }
    }

    public List<Notification> findForUser(int userId, String role) throws SQLException {
        String sql = "SELECT * FROM notifications WHERE user_id = ? AND UPPER(user_role) = UPPER(?) ORDER BY created_at DESC LIMIT 50";
        List<Notification> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, role);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Notification n = new Notification();
                    n.setId(rs.getInt("id"));
                    n.setUserId(rs.getInt("user_id"));
                    n.setRole(rs.getString("user_role"));
                    n.setTitle(rs.getString("title"));
                    n.setMessage(rs.getString("body"));
                    n.setRead(rs.getBoolean("is_read"));
                    Timestamp ts = rs.getTimestamp("created_at");
                    if (ts != null) n.setCreatedAt(ts.toLocalDateTime());
                    list.add(n);
                }
            }
        }
        return list;
    }

    public void markAllRead(int userId, String role) throws SQLException {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE user_id = ? AND UPPER(user_role) = UPPER(?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, role);
            ps.executeUpdate();
        }
    }
}
