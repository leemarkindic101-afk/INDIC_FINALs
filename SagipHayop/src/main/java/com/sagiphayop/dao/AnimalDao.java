package com.sagiphayop.dao;

import com.sagiphayop.model.Animal;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AnimalDao {

    private static final String SELECT =
            "SELECT a.animal_id, COALESCE(a.name, ''), a.species, COALESCE(a.breed, ''), "
          + "COALESCE(a.sex, ''), COALESCE(a.approx_age, ''), COALESCE(a.color, ''), a.status, "
          + "COALESCE(a.owner_id, 0), COALESCE(o.full_name, '') "
          + "FROM animals a "
          + "LEFT JOIN owners o ON o.owner_id = a.owner_id "
          + "LEFT JOIN barangays b ON b.barangay_id = o.barangay_id ";

    /** Inserts an animal and returns its new ID, or -1 on failure. ownerId may be null. */
    public int addAnimal(String name, String species, String breed, String sex, String approxAge,
                         String color, String status, Integer ownerId) {
        String sql = "INSERT INTO animals (owner_id, name, species, breed, sex, approx_age, color, status) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (ownerId == null) {
                ps.setNull(1, Types.INTEGER);
            } else {
                ps.setInt(1, ownerId);
            }
            ps.setString(2, name);
            ps.setString(3, species.toUpperCase());
            ps.setString(4, breed);
            ps.setString(5, sex.toUpperCase());
            ps.setString(6, approxAge);
            ps.setString(7, color);
            ps.setString(8, status.toUpperCase());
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

    public List<Animal> getAllAnimals() {
        return searchAnimals(null, null, null, null);
    }

    /**
     * Any argument may be null to skip that filter. Name and barangay match partial text; the barangay
     * filter matches the owner's barangay or the barangay of any rescue of that animal.
     */
    public List<Animal> searchAnimals(String name, String species, String barangay, String status) {
        String sql = SELECT
                + "WHERE (? IS NULL OR LOWER(COALESCE(a.name, '')) LIKE ?) "
                + "AND (? IS NULL OR a.species = ?) "
                + "AND (? IS NULL OR a.status = ?) "
                + "AND (? IS NULL OR LOWER(COALESCE(b.barangay_name, '')) LIKE ? "
                + "     OR EXISTS (SELECT 1 FROM rescues r JOIN barangays rb ON rb.barangay_id = r.barangay_id "
                + "                WHERE r.animal_id = a.animal_id AND LOWER(rb.barangay_name) LIKE ?)) "
                + "ORDER BY a.animal_id";
        List<Animal> animals = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            String namePattern = like(name);
            String brgyPattern = like(barangay);
            bind(ps, 1, namePattern);
            bind(ps, 2, namePattern);
            bind(ps, 3, species);
            bind(ps, 4, species);
            bind(ps, 5, status);
            bind(ps, 6, status);
            bind(ps, 7, brgyPattern);
            bind(ps, 8, brgyPattern);
            bind(ps, 9, brgyPattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    animals.add(map(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
        }
        return animals;
    }

    public Optional<Animal> findById(int animalId) {
        String sql = SELECT + "WHERE a.animal_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, animalId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
            return Optional.empty();
        }
    }

    /** Lifecycle change: updates the animal's status. */
    public boolean updateAnimalStatus(int animalId, String newStatus) {
        String sql = "UPDATE animals SET status = ? WHERE animal_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStatus.toUpperCase());
            ps.setInt(2, animalId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
            return false;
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

    private Animal map(ResultSet rs) throws SQLException {
        return new Animal(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5),
                rs.getString(6), rs.getString(7), rs.getString(8), rs.getInt(9), rs.getString(10));
    }
}
