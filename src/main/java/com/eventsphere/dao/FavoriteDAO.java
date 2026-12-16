package com.eventsphere.dao;

import com.eventsphere.model.Venue;
import com.eventsphere.util.DBUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class FavoriteDAO {

    public boolean isFavorite(int customerId, int venueId) throws SQLException {
        String sql = "SELECT 1 FROM favorites WHERE customer_id = ? AND venue_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            ps.setInt(2, venueId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void add(int customerId, int venueId) throws SQLException {
        String sql = "INSERT INTO favorites (customer_id, venue_id) VALUES (?, ?) ON CONFLICT DO NOTHING";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            ps.setInt(2, venueId);
            ps.executeUpdate();
        }
    }

    public void remove(int customerId, int venueId) throws SQLException {
        String sql = "DELETE FROM favorites WHERE customer_id = ? AND venue_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            ps.setInt(2, venueId);
            ps.executeUpdate();
        }
    }

    public List<Venue> findFavoriteVenues(int customerId) throws SQLException {
        String sql = "SELECT v.* FROM favorites f JOIN venues v ON f.venue_id = v.id WHERE f.customer_id = ? ORDER BY f.created_at DESC";
        List<Venue> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Venue v = new Venue();
                    v.setId(rs.getInt("id"));
                    v.setName(rs.getString("name"));
                    v.setEventType(rs.getString("event_type"));
                    v.setLocation(rs.getString("location"));
                    v.setDescription(rs.getString("description"));
                    v.setMaxCapacity(rs.getInt("max_capacity"));
                    v.setHourlyRate(rs.getBigDecimal("hourly_rate"));
                    v.setImageUrl(rs.getString("image_url"));
                    v.setModelUrl(rs.getString("model_url"));
                    v.setActive(rs.getBoolean("active"));
                    list.add(v);
                }
            }
        }
        return list;
    }
}
