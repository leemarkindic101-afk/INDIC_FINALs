package com.sagiphayop.dao;

import com.sagiphayop.model.Adoption;
import com.sagiphayop.model.Rescue;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Rescues and adoptions. Multi-table changes run in one transaction. */
public class RescueDao {

    private static final String SELECT_RESCUE =
            "SELECT r.rescue_id, r.animal_id, COALESCE(a.name, ''), a.species, r.date_rescued, "
          + "COALESCE(b.barangay_name, ''), COALESCE(r.location_found, ''), COALESCE(r.condition_notes, ''), "
          + "r.outcome, COALESCE(u.username, '') "
          + "FROM rescues r JOIN animals a ON a.animal_id = r.animal_id "
          + "LEFT JOIN barangays b ON b.barangay_id = r.barangay_id "
          + "LEFT JOIN users u ON u.id = r.handled_by ";

    /** Logs a rescue (outcome IN_SHELTER) and sets the animal's status to IN_SHELTER. Returns ID or -1. */
    public int logRescue(int animalId, int barangayId, String dateRescued, String location,
                         String conditionNotes, int handledBy) {
        String insert = "INSERT INTO rescues (animal_id, barangay_id, date_rescued, location_found, "
                      + "condition_notes, outcome, handled_by) VALUES (?, ?, ?, ?, ?, 'IN_SHELTER', ?)";
        String update = "UPDATE animals SET status = 'IN_SHELTER' WHERE animal_id = ?";
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(insert, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement up = conn.prepareStatement(update)) {
                ps.setInt(1, animalId);
                if (barangayId > 0) {
                    ps.setInt(2, barangayId);
                } else {
                    ps.setNull(2, Types.INTEGER);
                }
                ps.setString(3, dateRescued);
                ps.setString(4, location);
                ps.setString(5, conditionNotes);
                ps.setInt(6, handledBy);
                ps.executeUpdate();
                int id;
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    id = keys.next() ? keys.getInt(1) : -1;
                }
                up.setInt(1, animalId);
                up.executeUpdate();
                conn.commit();
                return id;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
            return -1;
        }
    }

    /** Rescues with the given outcome, or all rescues when outcome is null. Newest first. */
    public List<Rescue> getRescues(String outcome) {
        String sql = SELECT_RESCUE + "WHERE (? IS NULL OR r.outcome = ?) "
                   + "ORDER BY r.date_rescued DESC, r.rescue_id DESC";
        List<Rescue> rescues = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (outcome == null) {
                ps.setNull(1, Types.VARCHAR);
                ps.setNull(2, Types.VARCHAR);
            } else {
                ps.setString(1, outcome);
                ps.setString(2, outcome);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rescues.add(new Rescue(rs.getInt(1), rs.getInt(2), rs.getString(3), rs.getString(4),
                            rs.getString(5), rs.getString(6), rs.getString(7), rs.getString(8),
                            rs.getString(9), rs.getString(10)));
                }
            }
        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
        }
        return rescues;
    }

    public Optional<Rescue> findRescueById(int rescueId) {
        for (Rescue r : getRescues(null)) {
            if (r.id() == rescueId) {
                return Optional.of(r);
            }
        }
        return Optional.empty();
    }

    /** Sets a rescue outcome (RELEASED / DECEASED / IN_SHELTER) and keeps the animal's status in sync. */
    public boolean updateOutcome(int rescueId, int animalId, String newOutcome) {
        String updRescue = "UPDATE rescues SET outcome = ? WHERE rescue_id = ?";
        String updAnimal = "UPDATE animals SET status = ? WHERE animal_id = ?";
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement r = conn.prepareStatement(updRescue);
                 PreparedStatement a = conn.prepareStatement(updAnimal)) {
                r.setString(1, newOutcome.toUpperCase());
                r.setInt(2, rescueId);
                a.setString(1, newOutcome.toUpperCase());
                a.setInt(2, animalId);
                boolean ok = r.executeUpdate() == 1 && a.executeUpdate() == 1;
                if (ok) {
                    conn.commit();
                } else {
                    conn.rollback();
                }
                return ok;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Creates the adoption record, marks the rescue ADOPTED, and sets the animal to ADOPTED with the
     * adopter as owner. All three changes succeed or none do. Returns the adoption ID or -1.
     */
    public int createAdoption(int rescueId, int animalId, int adopterOwnerId, String dateAdopted,
                              int approvedBy, String followUpNotes) {
        String insert = "INSERT INTO adoptions (animal_id, adopter_owner_id, date_adopted, approved_by, "
                      + "follow_up_notes) VALUES (?, ?, ?, ?, ?)";
        String updRescue = "UPDATE rescues SET outcome = 'ADOPTED' WHERE rescue_id = ?";
        String updAnimal = "UPDATE animals SET status = 'ADOPTED', owner_id = ? WHERE animal_id = ?";
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ins = conn.prepareStatement(insert, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement r = conn.prepareStatement(updRescue);
                 PreparedStatement a = conn.prepareStatement(updAnimal)) {
                ins.setInt(1, animalId);
                ins.setInt(2, adopterOwnerId);
                ins.setString(3, dateAdopted);
                ins.setInt(4, approvedBy);
                ins.setString(5, followUpNotes);
                ins.executeUpdate();
                int id;
                try (ResultSet keys = ins.getGeneratedKeys()) {
                    id = keys.next() ? keys.getInt(1) : -1;
                }
                r.setInt(1, rescueId);
                r.executeUpdate();
                a.setInt(1, adopterOwnerId);
                a.setInt(2, animalId);
                a.executeUpdate();
                conn.commit();
                return id;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
            return -1;
        }
    }

    public List<Adoption> getAllAdoptions() {
        String sql = "SELECT d.adoption_id, d.animal_id, COALESCE(a.name, ''), a.species, o.full_name, "
                   + "d.date_adopted, COALESCE(u.username, ''), COALESCE(d.follow_up_notes, '') "
                   + "FROM adoptions d JOIN animals a ON a.animal_id = d.animal_id "
                   + "JOIN owners o ON o.owner_id = d.adopter_owner_id "
                   + "LEFT JOIN users u ON u.id = d.approved_by "
                   + "ORDER BY d.date_adopted DESC, d.adoption_id DESC";
        List<Adoption> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Adoption(rs.getInt(1), rs.getInt(2), rs.getString(3), rs.getString(4),
                        rs.getString(5), rs.getString(6), rs.getString(7), rs.getString(8)));
            }
        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
        }
        return list;
    }
}
