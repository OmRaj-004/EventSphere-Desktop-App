package com.eventsphere.dao;

import com.eventsphere.model.VenueHotspot;
import com.eventsphere.util.DBUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class VenueHotspotDAO {

    public List<VenueHotspot> findByVenue(int venueId) throws SQLException {
        String sql = "SELECT * FROM venue_hotspots WHERE venue_id = ? ORDER BY id ASC";
        List<VenueHotspot> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, venueId);
            try (ResultSet rs = ps.executeQuery()) {
                int idx = 0;
                while (rs.next()) {
                    VenueHotspot h = new VenueHotspot();
                    h.setId(rs.getInt("id"));
                    h.setVenueId(rs.getInt("venue_id"));
                    h.setLabel(rs.getString("zone_title"));
                    h.setLayer(rs.getString("zone_type") != null ? rs.getString("zone_type") : "SEATING");
                    // Spread hotspots cleanly across the 3D floorplan when coordinates aren't stored
                    h.setPosX((idx % 3 - 1) * 3.0);
                    h.setPosY(0.4);
                    h.setPosZ((idx / 3 - 0.5) * 2.5);
                    h.setDescription(rs.getString("description"));
                    list.add(h);
                    idx++;
                }
            }
        }
        return list;
    }

    public VenueHotspot insert(VenueHotspot h) throws SQLException {
        String sql = "INSERT INTO venue_hotspots (venue_id, mesh_name, zone_title, zone_type, description) VALUES (?, ?, ?, ?, ?) RETURNING id";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, h.getVenueId());
            ps.setString(2, h.getLabel().toLowerCase().replaceAll("\\s+", "_"));
            ps.setString(3, h.getLabel());
            ps.setString(4, h.getLayer());
            ps.setString(5, h.getDescription());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) h.setId(rs.getInt(1));
            }
        }
        return h;
    }

    public void delete(int hotspotId) throws SQLException {
        String sql = "DELETE FROM venue_hotspots WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, hotspotId);
            ps.executeUpdate();
        }
    }
}
