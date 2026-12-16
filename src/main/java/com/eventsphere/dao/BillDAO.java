package com.eventsphere.dao;

import com.eventsphere.model.Bill;
import com.eventsphere.util.DBUtil;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BillDAO {

    public Bill insert(Bill bill) throws SQLException {
        String sql = "INSERT INTO bills (bill_number, booking_id, customer_id, subtotal, advance_paid, balance_due, status) " +
                "VALUES (?, ?, (SELECT customer_id FROM bookings WHERE id = ?), ?, 0, ?, ?) RETURNING id, created_at";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, bill.getInvoiceNumber());
            ps.setInt(2, bill.getBookingId());
            ps.setInt(3, bill.getBookingId());
            ps.setBigDecimal(4, bill.getSubtotal());
            ps.setBigDecimal(5, bill.getTotalAmount());
            ps.setString(6, bill.getPaymentStatus() != null ? bill.getPaymentStatus() : "ISSUED");
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    bill.setId(rs.getInt("id"));
                    Timestamp ts = rs.getTimestamp("created_at");
                    if (ts != null) bill.setIssuedAt(ts.toLocalDateTime());
                }
            }
        }
        return bill;
    }

    public List<Bill> findByCustomer(int customerId) throws SQLException {
        String sql = "SELECT bl.*, v.name AS venue_name, c.full_name AS customer_name " +
                "FROM bills bl " +
                "JOIN bookings bk ON bl.booking_id = bk.id " +
                "JOIN venues v ON bk.venue_id = v.id " +
                "JOIN customer_users c ON bk.customer_id = c.id " +
                "WHERE bk.customer_id = ? ORDER BY bl.created_at DESC";
        List<Bill> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapBill(rs));
                }
            }
        }
        return list;
    }

    public void updatePaymentStatus(int billId, String status) throws SQLException {
        String sql = "UPDATE bills SET status = ?, balance_due = CASE WHEN ? = 'PAID' THEN 0 ELSE balance_due END WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, status);
            ps.setInt(3, billId);
            ps.executeUpdate();
        }
    }

    public void updateAmountsForBooking(int bookingId, BigDecimal subtotal, BigDecimal discount, BigDecimal total) throws SQLException {
        String sql = "UPDATE bills SET subtotal = ?, balance_due = GREATEST(0, ? - COALESCE(advance_paid, 0)) WHERE booking_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, subtotal);
            ps.setBigDecimal(2, total);
            ps.setInt(3, bookingId);
            ps.executeUpdate();
        }
    }

    private Bill mapBill(ResultSet rs) throws SQLException {
        Bill b = new Bill();
        b.setId(rs.getInt("id"));
        b.setBookingId(rs.getInt("booking_id"));
        b.setInvoiceNumber(rs.getString("bill_number"));
        b.setVenueName(rs.getString("venue_name"));
        b.setCustomerName(rs.getString("customer_name"));
        BigDecimal subtotal = rs.getBigDecimal("subtotal");
        BigDecimal advance = rs.getBigDecimal("advance_paid");
        BigDecimal balance = rs.getBigDecimal("balance_due");
        b.setSubtotal(subtotal != null ? subtotal : BigDecimal.ZERO);
        b.setDiscountAmount(BigDecimal.ZERO);
        b.setTaxAmount(BigDecimal.ZERO);
        BigDecimal total = (advance != null ? advance : BigDecimal.ZERO).add(balance != null ? balance : BigDecimal.ZERO);
        b.setTotalAmount(total.compareTo(BigDecimal.ZERO) > 0 ? total : b.getSubtotal());
        b.setPaymentStatus(rs.getString("status"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) b.setIssuedAt(ts.toLocalDateTime());
        return b;
    }
}
