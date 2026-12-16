package com.eventsphere.dao;

import com.eventsphere.model.AuditLog;
import com.eventsphere.model.User;
import com.eventsphere.util.DBUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AuditDAO {

    public void log(User actor, String action, String details) {
        String sql = "INSERT INTO audit_logs (actor_id, actor_role, action, detail) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (actor != null) {
                ps.setInt(1, actor.getId());
                ps.setString(2, actor.getRole().name());
            } else {
                ps.setNull(1, Types.INTEGER);
                ps.setString(2, "SYSTEM");
            }
            ps.setString(3, action);
            ps.setString(4, details);
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
    }

    public List<AuditLog> findRecent(int limit) throws SQLException {
        String sql = "SELECT * FROM audit_logs ORDER BY created_at DESC LIMIT ?";
        List<AuditLog> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AuditLog log = new AuditLog();
                    log.setId(rs.getInt("id"));
                    int aid = rs.getInt("actor_id");
                    if (!rs.wasNull()) log.setActorId(aid);
                    log.setActorRole(rs.getString("actor_role"));
                    log.setActorUsername(aid > 0 ? ("#" + aid) : "system");
                    log.setAction(rs.getString("action"));
                    log.setDetails(rs.getString("detail"));
                    Timestamp ts = rs.getTimestamp("created_at");
                    if (ts != null) log.setCreatedAt(ts.toLocalDateTime());
                    list.add(log);
                }
            }
        }
        return list;
    }
}
