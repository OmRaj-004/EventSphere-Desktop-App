package com.eventsphere.dao;

import com.eventsphere.model.Booking;
import com.eventsphere.util.DBUtil;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class BookingDAO {

    private static final String BASE_SELECT =
            "SELECT b.*, v.name AS venue_name, c.full_name AS customer_name, " +
            "COALESCE(e.name, b.booking_number) AS event_title, " +
            "COALESCE(e.event_date, b.booking_date) AS resolved_date, " +
            "e.start_time, e.end_time, COALESCE(e.expected_guests, 0) AS expected_guests " +
            "FROM bookings b " +
            "JOIN venues v ON b.venue_id = v.id " +
            "JOIN customer_users c ON b.customer_id = c.id " +
            "LEFT JOIN events e ON b.event_id = e.id ";

    public List<Booking> findByCustomer(int customerId) throws SQLException {
        return queryList(BASE_SELECT + "WHERE b.customer_id = ? ORDER BY b.created_at DESC", customerId);
    }

    public List<Booking> findByHost(int hostId) throws SQLException {
        return queryList(BASE_SELECT + "WHERE v.host_id = ? ORDER BY b.created_at DESC", hostId);
    }

    public List<Booking> findAll() throws SQLException {
        List<Booking> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "ORDER BY b.created_at DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapBooking(rs));
            }
        }
        return list;
    }

    private List<Booking> queryList(String sql, int id) throws SQLException {
        List<Booking> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapBooking(rs));
                }
            }
        }
        return list;
    }

    public boolean hasConflict(int venueId, LocalDate date, int startHour, int endHour) throws SQLException {
        return hasConflictExcluding(venueId, date, startHour, endHour, -1);
    }

    public boolean hasConflictExcluding(int venueId, LocalDate date, int startHour, int endHour, int excludeBookingId) throws SQLException {
        String sql = "SELECT 1 FROM bookings b LEFT JOIN events e ON b.event_id = e.id " +
                "WHERE b.venue_id = ? AND COALESCE(e.event_date, b.booking_date) = ? AND b.status <> 'CANCELLED' AND b.id <> ? " +
                "AND (e.start_time IS NULL OR e.end_time IS NULL OR (e.start_time < ? AND e.end_time > ?)) LIMIT 1";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, venueId);
            ps.setDate(2, Date.valueOf(date));
            ps.setInt(3, excludeBookingId);
            int endH = endHour >= 24 ? 23 : Math.max(0, endHour);
            ps.setTime(4, Time.valueOf(LocalTime.of(endH, endHour >= 24 ? 59 : 0)));
            ps.setTime(5, Time.valueOf(LocalTime.of(Math.min(23, Math.max(0, startHour)), 0)));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void updateBooking(Booking b) throws SQLException {
        String sql = "UPDATE bookings SET booking_date = ?, total_amount = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(b.getEventDate()));
            ps.setBigDecimal(2, b.getTotalAmount());
            ps.setInt(3, b.getId());
            ps.executeUpdate();
        }
        String evSql = "UPDATE events SET name = ?, event_date = ?, start_time = ?, end_time = ?, expected_guests = ? " +
                "WHERE id = (SELECT event_id FROM bookings WHERE id = ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(evSql)) {
            ps.setString(1, b.getEventTitle());
            ps.setDate(2, Date.valueOf(b.getEventDate()));
            ps.setTime(3, Time.valueOf(LocalTime.of(Math.min(23, Math.max(0, b.getStartHour())), 0)));
            int endH = b.getEndHour() >= 24 ? 23 : Math.max(0, b.getEndHour());
            ps.setTime(4, Time.valueOf(LocalTime.of(endH, b.getEndHour() >= 24 ? 59 : 0)));
            ps.setInt(5, b.getGuestCount());
            ps.setInt(6, b.getId());
            ps.executeUpdate();
        }
    }

    public Booking insert(Booking b) throws SQLException {
        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int eventId;
                String eventSql = "INSERT INTO events (name, event_type, event_date, start_time, end_time, expected_guests, venue_id, status) " +
                        "VALUES (?, 'Desktop Booking', ?, ?, ?, ?, ?, 'CONFIRMED') RETURNING id";
                try (PreparedStatement eps = conn.prepareStatement(eventSql)) {
                    eps.setString(1, b.getEventTitle());
                    eps.setDate(2, Date.valueOf(b.getEventDate()));
                    eps.setTime(3, Time.valueOf(LocalTime.of(Math.min(23, Math.max(0, b.getStartHour())), 0)));
                    int endH = b.getEndHour() >= 24 ? 23 : Math.max(0, b.getEndHour());
                    eps.setTime(4, Time.valueOf(LocalTime.of(endH, b.getEndHour() >= 24 ? 59 : 0)));
                    eps.setInt(5, b.getGuestCount());
                    eps.setInt(6, b.getVenueId());
                    try (ResultSet ers = eps.executeQuery()) {
                        ers.next();
                        eventId = ers.getInt(1);
                    }
                }

                String bookingNum = "BK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
                String sql = "INSERT INTO bookings (booking_number, event_id, venue_id, customer_id, booking_date, total_amount, status, notes) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING id";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, bookingNum);
                    ps.setInt(2, eventId);
                    ps.setInt(3, b.getVenueId());
                    ps.setInt(4, b.getCustomerId());
                    ps.setDate(5, Date.valueOf(b.getEventDate()));
                    ps.setBigDecimal(6, b.getTotalAmount());
                    ps.setString(7, b.getStatus() != null ? b.getStatus() : "PENDING");
                    ps.setString(8, b.getPromoCode() != null ? "Promo: " + b.getPromoCode() : null);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) b.setId(rs.getInt(1));
                    }
                }
                conn.commit();
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
        return b;
    }

    public void updateStatus(int bookingId, String status) throws SQLException {
        String sql = "UPDATE bookings SET status = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, bookingId);
            ps.executeUpdate();
        }
    }

    private Booking mapBooking(ResultSet rs) throws SQLException {
        Booking b = new Booking();
        b.setId(rs.getInt("id"));
        b.setCustomerId(rs.getInt("customer_id"));
        b.setCustomerName(rs.getString("customer_name"));
        b.setVenueId(rs.getInt("venue_id"));
        b.setVenueName(rs.getString("venue_name"));
        b.setEventTitle(rs.getString("event_title"));
        Date d = rs.getDate("resolved_date");
        if (d != null) b.setEventDate(d.toLocalDate());
        Time st = rs.getTime("start_time");
        Time et = rs.getTime("end_time");
        b.setStartHour(st != null ? st.toLocalTime().getHour() : 10);
        b.setEndHour(et != null ? et.toLocalTime().getHour() : 14);
        b.setGuestCount(rs.getInt("expected_guests"));
        b.setTotalAmount(rs.getBigDecimal("total_amount"));
        b.setStatus(rs.getString("status"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) b.setCreatedAt(ts.toLocalDateTime());
        return b;
    }
}
