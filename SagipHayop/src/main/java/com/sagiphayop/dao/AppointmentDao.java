package com.sagiphayop.dao;

import com.sagiphayop.model.Appointment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** All SQL for appointments lives here. */
public class AppointmentDao {

    private static final String SELECT =
            "SELECT a.id, a.user_id, u.username, a.pet_name, a.species, a.service, "
          + "a.appointment_date, a.time_slot, a.status "
          + "FROM appointments a JOIN users u ON u.id = a.user_id";

    /** Inserts a PENDING appointment and returns its ID, or -1 if it failed (e.g. slot already taken). */
    public int bookAppointment(int userId, String petName, String species, String service,
                               String date, String timeSlot) {
        String sql = "INSERT INTO appointments "
                + "(user_id, pet_name, species, service, appointment_date, time_slot) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setString(2, petName);
            ps.setString(3, species.toUpperCase());
            ps.setString(4, service);
            ps.setString(5, date);
            ps.setString(6, timeSlot);
            if (ps.executeUpdate() != 1) {
                return -1;
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : -1;
            }
        } catch (SQLException e) {
            return -1;   // unique slot index violated or other failure
        }
    }

    /** Time slots already taken (not cancelled) on the given ISO date. */
    public List<String> getBookedSlots(String date) {
        List<String> slots = new ArrayList<>();
        String sql = "SELECT time_slot FROM appointments WHERE appointment_date = ? AND status <> 'CANCELLED'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, date);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    slots.add(rs.getString("time_slot"));
                }
            }
        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
        }
        return slots;
    }

    public List<Appointment> getAppointmentsByUser(int userId) {
        return query(SELECT + " WHERE a.user_id = ? ORDER BY a.appointment_date, a.time_slot", userId);
    }

    public List<Appointment> getAllAppointments() {
        return query(SELECT + " ORDER BY a.appointment_date, a.time_slot", null);
    }

    public Optional<Appointment> findById(int appointmentId) {
        List<Appointment> found = query(SELECT + " WHERE a.id = ?", appointmentId);
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    /** Staff update: PENDING -> CONFIRMED -> COMPLETED, or CANCELLED. */
    public boolean updateStatus(int appointmentId, String newStatus) {
        String sql = "UPDATE appointments SET status = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStatus.toUpperCase());
            ps.setInt(2, appointmentId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
            return false;
        }
    }

    /** Owner cancel: only their own PENDING or CONFIRMED appointments. */
    public boolean cancelOwnAppointment(int appointmentId, int userId) {
        String sql = "UPDATE appointments SET status = 'CANCELLED' "
                   + "WHERE id = ? AND user_id = ? AND status IN ('PENDING', 'CONFIRMED')";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, appointmentId);
            ps.setInt(2, userId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
            return false;
        }
    }

    private List<Appointment> query(String sql, Integer param) {
        List<Appointment> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (param != null) {
                ps.setInt(1, param);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Appointment(rs.getInt("id"), rs.getInt("user_id"), rs.getString("username"),
                            rs.getString("pet_name"), rs.getString("species"), rs.getString("service"),
                            rs.getString("appointment_date"), rs.getString("time_slot"), rs.getString("status")));
                }
            }
        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
        }
        return list;
    }
}
