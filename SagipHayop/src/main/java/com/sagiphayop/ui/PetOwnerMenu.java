package com.sagiphayop.ui;

import com.sagiphayop.dao.ActivityLogDao;
import com.sagiphayop.dao.AppointmentDao;
import com.sagiphayop.model.Appointment;
import com.sagiphayop.model.User;
import com.sagiphayop.util.AppointmentTable;
import com.sagiphayop.util.InputUtil;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Scanner;

/** Pet Owner console: book, view and cancel clinic appointments. No SQL here. */
public class PetOwnerMenu {
    private static final List<String> SERVICES =
            List.of("Rabies Vaccination", "General Check-up", "Deworming", "Spay/Neuter Consultation");
    private static final List<String> TIME_SLOTS =
            List.of("09:00 AM", "10:00 AM", "11:00 AM", "01:00 PM", "02:00 PM", "03:00 PM");
    private static final List<String> SPECIES = List.of("DOG", "CAT", "OTHER");
    private static final int DAYS_OFFERED = 5;
    private static final DateTimeFormatter DISPLAY =
            DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.ENGLISH);

    private final AppointmentDao appointmentDao;
    private final ActivityLogDao activityLogDao;
    private final Scanner scanner;
    private final User currentUser;

    public PetOwnerMenu(AppointmentDao appointmentDao, ActivityLogDao activityLogDao,
                        Scanner scanner, User currentUser) {
        this.appointmentDao = appointmentDao;
        this.activityLogDao = activityLogDao;
        this.scanner = scanner;
        this.currentUser = currentUser;
    }

    public void show() {
        boolean running = true;
        while (running) {
            System.out.println("\n=== PET OWNER MENU (" + currentUser.username() + ") ===");
            System.out.println("1. Book an Appointment");
            System.out.println("2. View My Appointments");
            System.out.println("3. Cancel an Appointment");
            System.out.println("0. Logout");
            int choice = InputUtil.readInt(scanner, "Choose: ");
            switch (choice) {
                case 1 -> bookAppointment();
                case 2 -> viewMyAppointments();
                case 3 -> cancelAppointment();
                case 0 -> {
                    System.out.println("Logged out.");
                    running = false;
                }
                default -> System.out.println("Invalid choice. Please select 0-3.");
            }
        }
    }

    // ---------- Book ----------

    private void bookAppointment() {
        System.out.println("\n--- Book an Appointment (enter 0 to cancel at any step) ---");

        int serviceIdx = choose("Select a service:", SERVICES);
        if (serviceIdx < 0) {
            System.out.println("Booking cancelled.");
            return;
        }
        String service = SERVICES.get(serviceIdx);

        List<LocalDate> days = nextWeekdays(DAYS_OFFERED);
        List<String> dayLabels = new ArrayList<>();
        for (LocalDate d : days) {
            dayLabels.add(d.format(DISPLAY));
        }

        LocalDate date;
        String timeSlot;
        while (true) {
            int dayIdx = choose("Select a date (Mon-Fri):", dayLabels);
            if (dayIdx < 0) {
                System.out.println("Booking cancelled.");
                return;
            }
            date = days.get(dayIdx);
            List<String> booked = appointmentDao.getBookedSlots(date.toString());
            List<String> free = new ArrayList<>(TIME_SLOTS);
            free.removeAll(booked);
            if (free.isEmpty()) {
                System.out.println("Sorry, " + dayLabels.get(dayIdx) + " is fully booked. Pick another date.");
                continue;
            }
            int slotIdx = choose("Available time slots on " + dayLabels.get(dayIdx) + ":", free);
            if (slotIdx < 0) {
                System.out.println("Booking cancelled.");
                return;
            }
            timeSlot = free.get(slotIdx);
            break;
        }

        String petName = readPetName();
        if (petName == null) {
            System.out.println("Booking cancelled.");
            return;
        }
        int speciesIdx = choose("Select the pet's species:", SPECIES);
        if (speciesIdx < 0) {
            System.out.println("Booking cancelled.");
            return;
        }
        String species = SPECIES.get(speciesIdx);

        System.out.println("\nPlease review your appointment:");
        System.out.println("  Service : " + service);
        System.out.println("  Date    : " + date.format(DISPLAY));
        System.out.println("  Time    : " + timeSlot);
        System.out.println("  Pet     : " + petName + " (" + species + ")");
        System.out.print("Confirm booking? (Y/N): ");
        if (!scanner.nextLine().trim().equalsIgnoreCase("Y")) {
            System.out.println("Booking cancelled.");
            return;
        }

        int id = appointmentDao.bookAppointment(currentUser.id(), petName, species, service,
                date.toString(), timeSlot);
        if (id < 0) {
            System.out.println("That time slot was just taken. Please try booking again.");
            return;
        }
        System.out.println("SUCCESS: Appointment #" + id + " booked. Status: PENDING (awaiting confirmation).");
        activityLogDao.logAction(currentUser.id(), "APPOINTMENT_BOOKED",
                "Booked Appointment #" + id + " (" + service + ") for " + petName + " on "
                        + date + " " + timeSlot);
    }

    // ---------- View / cancel ----------

    private void viewMyAppointments() {
        List<Appointment> mine = appointmentDao.getAppointmentsByUser(currentUser.id());
        if (mine.isEmpty()) {
            System.out.println("You have no appointments yet.");
        } else {
            AppointmentTable.print(mine);
        }
    }

    private void cancelAppointment() {
        List<Appointment> mine = appointmentDao.getAppointmentsByUser(currentUser.id());
        List<Appointment> cancellable = new ArrayList<>();
        for (Appointment a : mine) {
            if (a.status().equals("PENDING") || a.status().equals("CONFIRMED")) {
                cancellable.add(a);
            }
        }
        if (cancellable.isEmpty()) {
            System.out.println("You have no appointments that can be cancelled.");
            return;
        }
        AppointmentTable.print(cancellable);
        while (true) {
            int id = InputUtil.readInt(scanner, "Enter Appointment ID to cancel (0 to go back): ");
            if (id == 0) {
                System.out.println("Cancelled.");
                return;
            }
            Optional<Appointment> target = cancellable.stream().filter(a -> a.id() == id).findFirst();
            if (target.isEmpty()) {
                System.out.println("Appointment ID " + id + " is not in your cancellable list. Try again.");
                continue;
            }
            if (appointmentDao.cancelOwnAppointment(id, currentUser.id())) {
                Appointment a = target.get();
                System.out.println("SUCCESS: Appointment #" + id + " has been cancelled.");
                activityLogDao.logAction(currentUser.id(), "APPOINTMENT_CANCELLED",
                        "Cancelled Appointment #" + id + " (" + a.service() + ") on " + a.date() + " " + a.timeSlot());
            } else {
                System.out.println("Could not cancel the appointment. Please try again.");
            }
            return;
        }
    }

    // ---------- Helpers ----------

    /** Shows numbered options plus 0 = cancel. Returns the zero-based index, or -1 if cancelled. */
    private int choose(String title, List<String> options) {
        System.out.println(title);
        for (int i = 0; i < options.size(); i++) {
            System.out.println("  " + (i + 1) + ". " + options.get(i));
        }
        System.out.println("  0. Cancel");
        while (true) {
            int c = InputUtil.readInt(scanner, "Choose: ");
            if (c == 0) {
                return -1;
            }
            if (c >= 1 && c <= options.size()) {
                return c - 1;
            }
            System.out.println("Invalid choice. Enter a number from 0 to " + options.size() + ".");
        }
    }

    private String readPetName() {
        while (true) {
            System.out.print("Pet's name (0 to cancel): ");
            String name = scanner.nextLine().trim();
            if (name.equals("0")) {
                return null;
            }
            if (!name.isEmpty() && name.length() <= 30) {
                return name;
            }
            System.out.println("Name must be 1-30 characters.");
        }
    }

    private List<LocalDate> nextWeekdays(int count) {
        List<LocalDate> days = new ArrayList<>();
        LocalDate d = LocalDate.now().plusDays(1);
        while (days.size() < count) {
            if (d.getDayOfWeek() != DayOfWeek.SATURDAY && d.getDayOfWeek() != DayOfWeek.SUNDAY) {
                days.add(d);
            }
            d = d.plusDays(1);
        }
        return days;
    }
}
