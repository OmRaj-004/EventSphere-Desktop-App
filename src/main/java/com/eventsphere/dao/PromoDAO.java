package com.eventsphere.dao;

import com.eventsphere.model.PromoCode;
import com.eventsphere.util.DBUtil;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PromoDAO {

    public Optional<PromoCode> findValidByCode(String code) throws SQLException {
        String sql = "SELECT * FROM promocodes WHERE UPPER(code) = UPPER(?) AND active = TRUE AND used_count < max_uses";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapPromo(rs));
                }
            }
        }
        return Optional.empty();
    }

    public List<PromoCode> findAll() throws SQLException {
        String sql = "SELECT * FROM promocodes ORDER BY id DESC";
        List<PromoCode> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapPromo(rs));
            }
        }
        return list;
    }

    public PromoCode insert(PromoCode p) throws SQLException {
        String sql = "INSERT INTO promocodes (code, percent_off, max_uses, active) VALUES (?, ?, ?, ?) RETURNING id";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getCode().trim().toUpperCase());
            ps.setInt(2, p.getDiscountPercent().intValue());
            ps.setInt(3, p.getMaxUses());
            ps.setBoolean(4, p.isActive());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) p.setId(rs.getInt(1));
            }
        }
        return p;
    }

    public void incrementUsage(String code) throws SQLException {
        String sql = "UPDATE promocodes SET used_count = used_count + 1 WHERE UPPER(code) = UPPER(?) AND used_count < max_uses";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code.trim());
            ps.executeUpdate();
        }
    }

    public void setActive(int promoId, boolean active) throws SQLException {
        String sql = "UPDATE promocodes SET active = ? WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, promoId);
            ps.executeUpdate();
        }
    }

    private PromoCode mapPromo(ResultSet rs) throws SQLException {
        PromoCode p = new PromoCode();
        p.setId(rs.getInt("id"));
        p.setCode(rs.getString("code"));
        p.setDiscountPercent(BigDecimal.valueOf(rs.getInt("percent_off")));
        p.setMaxUses(rs.getInt("max_uses"));
        p.setUsedCount(rs.getInt("used_count"));
        p.setActive(rs.getBoolean("active"));
        return p;
    }
}
