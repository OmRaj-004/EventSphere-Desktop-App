package com.eventsphere.dao;

import com.eventsphere.model.Venue;
import com.eventsphere.util.DBUtil;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class VenueDAO {

    public List<Venue> findActive(String eventType, String location, Integer minCapacity, BigDecimal maxRate) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT v.*, h.full_name AS host_name FROM venues v LEFT JOIN host_users h ON v.host_id = h.id WHERE COALESCE(v.available, TRUE) = TRUE"
        );
        List<Object> params = new ArrayList<>();
        if (eventType != null && !eventType.isBlank() && !"ALL".equalsIgnoreCase(eventType)) {
            sql.append(" AND LOWER(v.event_type) LIKE LOWER(?)");
            params.add("%" + eventType.trim() + "%");
        }
        if (location != null && !location.isBlank()) {
            sql.append(" AND LOWER(v.location) LIKE LOWER(?)");
            params.add("%" + location.trim() + "%");
        }
        if (minCapacity != null && minCapacity > 0) {
            sql.append(" AND v.max_capacity >= ?");
            params.add(minCapacity);
        }
        if (maxRate != null && maxRate.compareTo(BigDecimal.ZERO) > 0) {
            sql.append(" AND v.hourly_rate <= ?");
            params.add(maxRate);
        }
        sql.append(" ORDER BY v.id DESC");

        List<Venue> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapVenue(rs));
                }
            }
        }
        return list;
    }

    public List<Venue> findAll() throws SQLException {
        String sql = "SELECT v.*, h.full_name AS host_name FROM venues v LEFT JOIN host_users h ON v.host_id = h.id ORDER BY v.id DESC";
        List<Venue> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapVenue(rs));
            }
        }
        return list;
    }

    public List<Venue> findByHost(int hostId) throws SQLException {
        String sql = "SELECT v.*, h.full_name AS host_name FROM venues v LEFT JOIN host_users h ON v.host_id = h.id WHERE v.host_id = ? ORDER BY v.id DESC";
        List<Venue> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, hostId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapVenue(rs));
                }
            }
        }
        return list;
    }

    public Venue insert(Venue v) throws SQLException {
        String sql = "INSERT INTO venues (host_id, name, event_type, location, description, max_capacity, hourly_rate, image_url, model_url, available, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'AVAILABLE') RETURNING id";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (v.getHostId() != null) ps.setInt(1, v.getHostId());
            else ps.setNull(1, Types.INTEGER);
            ps.setString(2, v.getName());
            ps.setString(3, v.getEventType());
            ps.setString(4, v.getLocation());
            ps.setString(5, v.getDescription());
            ps.setInt(6, v.getMaxCapacity());
            ps.setBigDecimal(7, v.getHourlyRate());
            ps.setString(8, v.getImageUrl());
            ps.setString(9, v.getModelUrl());
            ps.setBoolean(10, v.isActive());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) v.setId(rs.getInt(1));
            }
        }
        return v;
    }

    public void update(Venue v) throws SQLException {
        String sql = "UPDATE venues SET name = ?, event_type = ?, location = ?, description = ?, max_capacity = ?, hourly_rate = ?, image_url = ?, model_url = ?, available = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, v.getName());
            ps.setString(2, v.getEventType());
            ps.setString(3, v.getLocation());
            ps.setString(4, v.getDescription());
            ps.setInt(5, v.getMaxCapacity());
            ps.setBigDecimal(6, v.getHourlyRate());
            ps.setString(7, v.getImageUrl());
            ps.setString(8, v.getModelUrl());
            ps.setBoolean(9, v.isActive());
            ps.setInt(10, v.getId());
            ps.executeUpdate();
        }
    }

    public void delete(int venueId) throws SQLException {
        String sql = "DELETE FROM venues WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, venueId);
            ps.executeUpdate();
        }
    }

    private Venue mapVenue(ResultSet rs) throws SQLException {
        Venue v = new Venue();
        v.setId(rs.getInt("id"));
        int hostId = rs.getInt("host_id");
        if (!rs.wasNull()) v.setHostId(hostId);
        v.setHostName(rs.getString("host_name"));
        v.setName(rs.getString("name"));
        v.setEventType(rs.getString("event_type"));
        v.setLocation(rs.getString("location"));
        v.setDescription(rs.getString("description"));
        v.setMaxCapacity(rs.getInt("max_capacity"));
        v.setHourlyRate(rs.getBigDecimal("hourly_rate"));
        v.setImageUrl(rs.getString("image_url"));
        v.setModelUrl(rs.getString("model_url"));
        v.setActive(rs.getBoolean("available"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) v.setCreatedAt(ts.toLocalDateTime());
        return v;
    }
}
