package com.eventsphere.dao;

import com.eventsphere.model.VenueBlackout;
import com.eventsphere.util.DBUtil;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class VenueBlackoutDAO {

    public List<VenueBlackout> findByVenue(int venueId) throws SQLException {
        String sql = "SELECT b.*, v.name AS venue_name FROM venue_blackouts b JOIN venues v ON b.venue_id = v.id WHERE b.venue_id = ? ORDER BY b.blackout_date ASC";
        return queryBlackouts(sql, venueId);
    }

    public List<VenueBlackout> findByHost(int hostId) throws SQLException {
        String sql = "SELECT b.*, v.name AS venue_name FROM venue_blackouts b JOIN venues v ON b.venue_id = v.id WHERE v.host_id = ? ORDER BY b.blackout_date ASC";
        return queryBlackouts(sql, hostId);
    }

    private List<VenueBlackout> queryBlackouts(String sql, int id) throws SQLException {
        List<VenueBlackout> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    VenueBlackout b = new VenueBlackout();
                    b.setId(rs.getInt("id"));
                    b.setVenueId(rs.getInt("venue_id"));
                    b.setVenueName(rs.getString("venue_name"));
                    LocalDate d = rs.getDate("blackout_date").toLocalDate();
                    b.setStartDate(d);
                    b.setEndDate(d);
                    b.setReason(rs.getString("reason"));
                    list.add(b);
                }
            }
        }
        return list;
    }

    public boolean isBlackedOut(int venueId, LocalDate date) throws SQLException {
        String sql = "SELECT 1 FROM venue_blackouts WHERE venue_id = ? AND blackout_date = ? LIMIT 1";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, venueId);
            ps.setDate(2, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public VenueBlackout insert(VenueBlackout b) throws SQLException {
        String sql = "INSERT INTO venue_blackouts (venue_id, blackout_date, reason, created_by_role) VALUES (?, ?, ?, 'HOST') RETURNING id";
        LocalDate cur = b.getStartDate();
        LocalDate end = b.getEndDate() != null ? b.getEndDate() : cur;
        while (!cur.isAfter(end)) {
            try (Connection conn = DBUtil.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, b.getVenueId());
                ps.setDate(2, Date.valueOf(cur));
                ps.setString(3, b.getReason());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) b.setId(rs.getInt(1));
                }
            }
            cur = cur.plusDays(1);
        }
        return b;
    }

    public void delete(int blackoutId) throws SQLException {
        String sql = "DELETE FROM venue_blackouts WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, blackoutId);
            ps.executeUpdate();
        }
    }
}
