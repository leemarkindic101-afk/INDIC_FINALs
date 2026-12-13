package com.sagiphayop.dao;

import com.sagiphayop.model.Owner;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class OwnerDao {

    private static final String SELECT =
            "SELECT o.owner_id, o.full_name, COALESCE(o.contact_no, ''), COALESCE(o.address, ''), "
          + "COALESCE(b.barangay_name, ''), o.status "
          + "FROM owners o LEFT JOIN barangays b ON b.barangay_id = o.barangay_id ";

    /** Inserts an owner and returns the new ID, or -1 on failure. */
    public int addOwner(String fullName, String contactNo, String address, int barangayId) {
        String sql = "INSERT INTO owners (full_name, contact_no, address, barangay_id) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, fullName);
            ps.setString(2, contactNo);
            ps.setString(3, address);
            ps.setInt(4, barangayId);
            if (ps.executeUpdate() != 1) {
                return -1;
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : -1;
            }
        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
            return -1;
        }
    }

    public List<Owner> getAllOwners() {
        return searchOwners(null, null, null);
    }

    /** Any argument may be null to skip that filter. Name and barangay match partial text. */
    public List<Owner> searchOwners(String name, String barangay, String status) {
        String sql = SELECT
                + "WHERE (? IS NULL OR LOWER(o.full_name) LIKE ?) "
                + "AND (? IS NULL OR LOWER(COALESCE(b.barangay_name, '')) LIKE ?) "
                + "AND (? IS NULL OR o.status = ?) "
                + "ORDER BY o.owner_id";
        List<Owner> owners = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            String namePattern = like(name);
            String brgyPattern = like(barangay);
            bind(ps, 1, namePattern);
            bind(ps, 2, namePattern);
            bind(ps, 3, brgyPattern);
            bind(ps, 4, brgyPattern);
            bind(ps, 5, status);
            bind(ps, 6, status);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    owners.add(map(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
        }
        return owners;
    }

    public Optional<Owner> findById(int ownerId) {
        String sql = SELECT + "WHERE o.owner_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, ownerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
            return Optional.empty();
        }
    }

    private static String like(String text) {
        return text == null ? null : "%" + text.toLowerCase() + "%";
    }

    private static void bind(PreparedStatement ps, int index, String value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, value);
        }
    }

    private Owner map(ResultSet rs) throws SQLException {
        return new Owner(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4),
                rs.getString(5), rs.getString(6));
    }
}
