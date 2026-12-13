package com.sagiphayop.dao;

import com.sagiphayop.model.VaccinationRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class VaccinationDao {

    /** Records a vaccination dose. Dates are ISO yyyy-MM-dd. */
    public boolean recordVaccination(int animalId, String vaccineName, String batchNo,
                                     String dateGiven, String nextDueDate, int administeredBy) {
        String sql = "INSERT INTO vaccinations "
                + "(animal_id, vaccine_name, batch_no, date_given, next_due_date, administered_by) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, animalId);
            ps.setString(2, vaccineName);
            ps.setString(3, batchNo);
            ps.setString(4, dateGiven);
            ps.setString(5, nextDueDate);
            ps.setInt(6, administeredBy);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
            return false;
        }
    }

    /** Full history of one animal, newest dose first. */
    public List<VaccinationRecord> getHistoryByAnimal(int animalId) {
        String sql = "SELECT v.vaccination_id, v.vaccine_name, COALESCE(v.batch_no, ''), v.date_given, "
                   + "COALESCE(v.next_due_date, ''), COALESCE(u.username, '') "
                   + "FROM vaccinations v LEFT JOIN users u ON u.id = v.administered_by "
                   + "WHERE v.animal_id = ? ORDER BY v.date_given DESC, v.vaccination_id DESC";
        List<VaccinationRecord> history = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, animalId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    history.add(new VaccinationRecord(rs.getInt(1), rs.getString(2), rs.getString(3),
                            rs.getString(4), rs.getString(5), rs.getString(6)));
                }
            }
        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
        }
        return history;
    }
}
