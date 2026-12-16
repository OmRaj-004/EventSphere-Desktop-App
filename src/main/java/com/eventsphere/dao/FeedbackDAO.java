package com.eventsphere.dao;

import com.eventsphere.model.Feedback;
import com.eventsphere.util.DBUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class FeedbackDAO {

    public List<Feedback> findByVenue(int venueId) throws SQLException {
        String sql = "SELECT f.*, c.full_name AS customer_name, v.name AS venue_name " +
                "FROM feedback f JOIN customer_users c ON f.customer_id = c.id JOIN venues v ON f.venue_id = v.id " +
                "WHERE f.venue_id = ? ORDER BY f.created_at DESC";
        List<Feedback> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, venueId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapFeedback(rs));
                }
            }
        }
        return list;
    }

    public List<Feedback> findAll() throws SQLException {
        String sql = "SELECT f.*, c.full_name AS customer_name, v.name AS venue_name " +
                "FROM feedback f JOIN customer_users c ON f.customer_id = c.id JOIN venues v ON f.venue_id = v.id " +
                "ORDER BY f.created_at DESC";
        List<Feedback> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapFeedback(rs));
            }
        }
        return list;
    }

    public void insert(int customerId, int venueId, int rating, String comment) throws SQLException {
        String sql = "INSERT INTO feedback (customer_id, venue_id, rating, comment) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            ps.setInt(2, venueId);
            ps.setInt(3, rating);
            ps.setString(4, comment);
            ps.executeUpdate();
        }
    }

    public void setModerated(int feedbackId, boolean moderated) throws SQLException {
        // Real schema does not have a 'moderated' column on feedback
    }

    private Feedback mapFeedback(ResultSet rs) throws SQLException {
        Feedback f = new Feedback();
        f.setId(rs.getInt("id"));
        f.setCustomerId(rs.getInt("customer_id"));
        f.setCustomerName(rs.getString("customer_name"));
        f.setVenueId(rs.getInt("venue_id"));
        f.setVenueName(rs.getString("venue_name"));
        f.setRating(rs.getInt("rating"));
        f.setComment(rs.getString("comment"));
        f.setModerated(true);
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) f.setCreatedAt(ts.toLocalDateTime());
        return f;
    }
}
