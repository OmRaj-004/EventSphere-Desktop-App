package com.eventsphere.dao;

import com.eventsphere.model.WaitlistEntry;
import com.eventsphere.util.DBUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class WaitlistDAO {

    public void join(int customerId, int venueId, java.time.LocalDate desiredDate, String notes) throws SQLException {
        String sql = "INSERT INTO waitlist (customer_id, venue_id, desired_date) VALUES (?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            ps.setInt(2, venueId);
            ps.setDate(3, Date.valueOf(desiredDate));
            ps.executeUpdate();
        }
    }

    public List<WaitlistEntry> findByCustomer(int customerId) throws SQLException {
        String sql = "SELECT w.*, v.name AS venue_name FROM waitlist w JOIN venues v ON w.venue_id = v.id WHERE w.customer_id = ? ORDER BY w.created_at DESC";
        List<WaitlistEntry> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    WaitlistEntry e = new WaitlistEntry();
                    e.setId(rs.getInt("id"));
                    e.setCustomerId(rs.getInt("customer_id"));
                    e.setVenueId(rs.getInt("venue_id"));
                    e.setVenueName(rs.getString("venue_name"));
                    e.setDesiredDate(rs.getDate("desired_date").toLocalDate());
                    e.setStatus(rs.getString("status"));
                    Timestamp ts = rs.getTimestamp("created_at");
                    if (ts != null) e.setCreatedAt(ts.toLocalDateTime());
                    list.add(e);
                }
            }
        }
        return list;
    }
}
