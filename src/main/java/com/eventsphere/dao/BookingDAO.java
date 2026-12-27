package com.eventsphere.dao;

import com.eventsphere.desktop.service.BookingService;
import com.eventsphere.model.Bill;
import com.eventsphere.model.Booking;
import com.eventsphere.model.PromoCode;
import com.eventsphere.util.DBUtil;
import com.eventsphere.util.TokenUtil;

import java.math.BigDecimal;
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

    public record BookingCreationResult(Booking booking, Bill bill) {
    }

    public BookingCreationResult createBookingWithBillAtomic(Booking b, String promoCode) throws SQLException {
        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // 1. Lock venue row to serialize concurrent bookings for the same venue
                BigDecimal hourlyRate;
                int maxCapacity;
                try (PreparedStatement vps = conn.prepareStatement(
                        "SELECT hourly_rate, max_capacity FROM venues WHERE id = ? FOR UPDATE")) {
                    vps.setInt(1, b.getVenueId());
                    try (ResultSet vrs = vps.executeQuery()) {
                        if (!vrs.next()) {
                            throw new IllegalStateException("Selected venue no longer exists.");
                        }
                        hourlyRate = vrs.getBigDecimal("hourly_rate");
                        maxCapacity = vrs.getInt("max_capacity");
                    }
                }
                if (b.getGuestCount() > maxCapacity) {
                    throw new IllegalStateException("Guest count exceeds venue capacity (" + maxCapacity + ").");
                }

                // 2. Check blackout date on the locked transaction
                try (PreparedStatement bps = conn.prepareStatement(
                        "SELECT 1 FROM venue_blackouts WHERE venue_id = ? AND blackout_date = ? LIMIT 1")) {
                    bps.setInt(1, b.getVenueId());
                    bps.setDate(2, Date.valueOf(b.getEventDate()));
                    try (ResultSet brs = bps.executeQuery()) {
                        if (brs.next()) {
                            throw new IllegalStateException("Venue is blacked out on this date. You can join the waitlist.");
                        }
                    }
                }

                // 3. Check time-slot conflict on the locked transaction
                int endH = b.getEndHour() >= 24 ? 23 : Math.max(0, b.getEndHour());
                Time startTime = Time.valueOf(LocalTime.of(Math.min(23, Math.max(0, b.getStartHour())), 0));
                Time endTime = Time.valueOf(LocalTime.of(endH, b.getEndHour() >= 24 ? 59 : 0));
                try (PreparedStatement cps = conn.prepareStatement(
                        "SELECT 1 FROM bookings b LEFT JOIN events e ON b.event_id = e.id " +
                        "WHERE b.venue_id = ? AND COALESCE(e.event_date, b.booking_date) = ? AND b.status <> 'CANCELLED' " +
                        "AND (e.start_time IS NULL OR e.end_time IS NULL OR (e.start_time < ? AND e.end_time > ?)) LIMIT 1")) {
                    cps.setInt(1, b.getVenueId());
                    cps.setDate(2, Date.valueOf(b.getEventDate()));
                    cps.setTime(3, endTime);
                    cps.setTime(4, startTime);
                    try (ResultSet crs = cps.executeQuery()) {
                        if (crs.next()) {
                            throw new IllegalStateException("Time slot conflicts with an existing booking. Try another slot or join waitlist.");
                        }
                    }
                }

                // 4. Atomically claim promo code if provided
                PromoCode promo = null;
                Integer promoId = null;
                String appliedPromo = null;
                if (promoCode != null && !promoCode.isBlank()) {
                    try (PreparedStatement pps = conn.prepareStatement(
                            "UPDATE promocodes SET used_count = used_count + 1 " +
                            "WHERE UPPER(code) = UPPER(?) AND active = TRUE AND used_count < max_uses " +
                            "RETURNING id, code, percent_off")) {
                        pps.setString(1, promoCode.trim());
                        try (ResultSet prs = pps.executeQuery()) {
                            if (!prs.next()) {
                                throw new IllegalStateException("Promo code is invalid, inactive, or exhausted.");
                            }
                            promoId = prs.getInt("id");
                            appliedPromo = prs.getString("code");
                            promo = new PromoCode();
                            promo.setId(promoId);
                            promo.setCode(appliedPromo);
                            promo.setDiscountPercent(BigDecimal.valueOf(prs.getInt("percent_off")));
                        }
                    }
                }

                // 5. Compute authoritative quote
                BookingService.BookingQuote quote = new BookingService()
                        .calculateQuote(hourlyRate, b.getStartHour(), b.getEndHour(), promo);
                b.setPromoCode(appliedPromo);
                b.setTotalAmount(quote.total());
                if (b.getStatus() == null) b.setStatus("PENDING");

                // 6. Insert event
                int eventId;
                try (PreparedStatement eps = conn.prepareStatement(
                        "INSERT INTO events (name, event_type, event_date, start_time, end_time, expected_guests, venue_id, status) " +
                        "VALUES (?, 'Desktop Booking', ?, ?, ?, ?, ?, 'CONFIRMED') RETURNING id")) {
                    eps.setString(1, b.getEventTitle());
                    eps.setDate(2, Date.valueOf(b.getEventDate()));
                    eps.setTime(3, startTime);
                    eps.setTime(4, endTime);
                    eps.setInt(5, b.getGuestCount());
                    eps.setInt(6, b.getVenueId());
                    try (ResultSet ers = eps.executeQuery()) {
                        ers.next();
                        eventId = ers.getInt(1);
                    }
                }

                // 7. Insert booking
                String bookingNum = "BK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
                try (PreparedStatement bkps = conn.prepareStatement(
                        "INSERT INTO bookings (booking_number, event_id, venue_id, customer_id, booking_date, total_amount, status, notes, discount_amount, promo_id) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id")) {
                    bkps.setString(1, bookingNum);
                    bkps.setInt(2, eventId);
                    bkps.setInt(3, b.getVenueId());
                    bkps.setInt(4, b.getCustomerId());
                    bkps.setDate(5, Date.valueOf(b.getEventDate()));
                    bkps.setBigDecimal(6, quote.total());
                    bkps.setString(7, b.getStatus());
                    bkps.setString(8, appliedPromo != null ? "Promo: " + appliedPromo : null);
                    bkps.setBigDecimal(9, quote.discount());
                    if (promoId != null) bkps.setInt(10, promoId);
                    else bkps.setNull(10, Types.INTEGER);
                    try (ResultSet bkrs = bkps.executeQuery()) {
                        if (bkrs.next()) b.setId(bkrs.getInt(1));
                    }
                }

                // 8. Insert bill
                Bill bill = new Bill();
                bill.setBookingId(b.getId());
                bill.setInvoiceNumber(TokenUtil.generateInvoiceNumber());
                bill.setSubtotal(quote.subtotal());
                bill.setDiscountAmount(quote.discount());
                bill.setTaxAmount(BigDecimal.ZERO);
                bill.setTotalAmount(quote.total());
                bill.setPaymentStatus("ISSUED");
                try (PreparedStatement blps = conn.prepareStatement(
                        "INSERT INTO bills (bill_number, booking_id, customer_id, subtotal, advance_paid, balance_due, status) " +
                        "VALUES (?, ?, ?, ?, 0, ?, 'ISSUED') RETURNING id, created_at")) {
                    blps.setString(1, bill.getInvoiceNumber());
                    blps.setInt(2, b.getId());
                    blps.setInt(3, b.getCustomerId());
                    blps.setBigDecimal(4, quote.subtotal());
                    blps.setBigDecimal(5, quote.total());
                    try (ResultSet blrs = blps.executeQuery()) {
                        if (blrs.next()) {
                            bill.setId(blrs.getInt("id"));
                            Timestamp ts = blrs.getTimestamp("created_at");
                            if (ts != null) bill.setIssuedAt(ts.toLocalDateTime());
                        }
                    }
                }

                conn.commit();
                return new BookingCreationResult(b, bill);
            } catch (Exception ex) {
                conn.rollback();
                if (ex instanceof SQLException sqle) throw sqle;
                if (ex instanceof RuntimeException re) throw re;
                throw new SQLException(ex);
            } finally {
                conn.setAutoCommit(true);
            }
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
