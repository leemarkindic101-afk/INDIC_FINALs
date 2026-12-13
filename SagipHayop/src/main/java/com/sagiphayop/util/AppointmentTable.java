package com.sagiphayop.util;

import com.sagiphayop.model.Appointment;

import java.util.List;

/** Prints an aligned appointment table (shared by the Pet Owner and Vet Technician menus). */
public final class AppointmentTable {
    private AppointmentTable() { }

    public static void print(List<Appointment> list) {
        String row = "%-4s | %-12s | %-12s | %-24s | %-10s | %-8s | %-10s%n";
        String line = "-".repeat(4 + 3 + 12 + 3 + 12 + 3 + 24 + 3 + 10 + 3 + 8 + 3 + 10);
        System.out.println(line);
        System.out.printf(row, "ID", "Owner", "Pet", "Service", "Date", "Time", "Status");
        System.out.println(line);
        for (Appointment a : list) {
            System.out.printf(row, a.id(), cut(a.ownerName(), 12), cut(a.petName(), 12),
                    cut(a.service(), 24), a.date(), a.timeSlot(), a.status());
        }
        System.out.println(line);
        System.out.println("Total: " + list.size() + " appointment(s)");
    }

    private static String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 2) + "..";
    }
}
