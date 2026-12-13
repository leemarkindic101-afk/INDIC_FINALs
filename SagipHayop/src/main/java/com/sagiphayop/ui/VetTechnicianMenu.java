package com.sagiphayop.ui;

import com.sagiphayop.dao.Daos;
import com.sagiphayop.model.Animal;
import com.sagiphayop.model.Appointment;
import com.sagiphayop.model.Rescue;
import com.sagiphayop.model.User;
import com.sagiphayop.util.AppointmentTable;
import com.sagiphayop.util.InputUtil;
import com.sagiphayop.util.Tables;

import java.util.List;
import java.util.Optional;
import java.util.Scanner;

/** Vet Technician console. Routes to the create/view menus and handles status updates. No SQL here. */
public class VetTechnicianMenu {
    private static final List<String> APPOINTMENT_STATUSES = List.of("CONFIRMED", "COMPLETED", "CANCELLED");
    private static final List<String> OPEN_RESCUE_OUTCOMES = List.of("RELEASED", "DECEASED");

    private final Daos daos;
    private final Scanner scanner;
    private final User currentUser;

    public VetTechnicianMenu(Daos daos, Scanner scanner, User currentUser) {
        this.daos = daos;
        this.scanner = scanner;
        this.currentUser = currentUser;
    }

    public void show() {
        boolean running = true;
        while (running) {
            System.out.println("\n=== VET TECHNICIAN MENU (" + currentUser.username() + ") ===");
            System.out.println("1. Create Records (owners, animals, vaccinations, rescues, adoptions)");
            System.out.println("2. View / Search Records");
            System.out.println("3. Update Animal Status");
            System.out.println("4. Update Rescue Outcome (Released / Deceased)");
            System.out.println("5. View All Appointments");
            System.out.println("6. Update Appointment Status");
            System.out.println("0. Logout");
            int choice = InputUtil.readInt(scanner, "Choose: ");
            switch (choice) {
                case 1 -> new CreateRecordsMenu(daos, scanner, currentUser).show();
                case 2 -> new ViewRecordsMenu(daos, scanner).show();
                case 3 -> updateAnimalStatus();
                case 4 -> updateRescueOutcome();
                case 5 -> viewAppointments();
                case 6 -> updateAppointmentStatus();
                case 0 -> {
                    System.out.println("Logged out.");
                    running = false;
                }
                default -> System.out.println("Invalid choice. Please select 0-6.");
            }
        }
    }

    // ---------- Animal status ----------

    private void updateAnimalStatus() {
        List<Animal> animals = daos.animals().getAllAnimals();
        if (animals.isEmpty()) {
            System.out.println("No animals registered yet.");
            return;
        }
        Tables.printAnimals(animals);
        Animal animal = null;
        while (animal == null) {
            int id = InputUtil.readInt(scanner, "Enter Animal ID to update (0 to cancel): ");
            if (id == 0) {
                System.out.println("Cancelled.");
                return;
            }
            for (Animal a : animals) {
                if (a.id() == id) {
                    animal = a;
                }
            }
            if (animal == null) {
                System.out.println("Animal ID " + id + " does not exist. Try again.");
            }
        }
        String newStatus = InputUtil.readChoice(scanner, "new status " + Animal.STATUSES, Animal.STATUSES);
        if (newStatus == null) {
            System.out.println("Update cancelled.");
            return;
        }
        if (newStatus.equals(animal.status())) {
            System.out.println("Animal #" + animal.id() + " is already " + newStatus + ".");
            return;
        }
        if (daos.animals().updateAnimalStatus(animal.id(), newStatus)) {
            System.out.println("SUCCESS: Animal #" + animal.id() + " status changed to " + newStatus + ".");
            daos.logs().logAction(currentUser.id(), "ANIMAL_STATUS_UPDATED",
                    "Updated Animal #" + animal.id() + " status from " + animal.status() + " to " + newStatus);
        } else {
            System.out.println("Update failed. Please try again.");
        }
    }

    // ---------- Rescue outcome ----------

    private void updateRescueOutcome() {
        List<Rescue> inShelter = daos.rescues().getRescues("IN_SHELTER");
        if (inShelter.isEmpty()) {
            System.out.println("There are no animals currently in the shelter.");
            return;
        }
        Tables.printRescues(inShelter);
        Rescue rescue = null;
        while (rescue == null) {
            int id = InputUtil.readInt(scanner, "Enter Rescue ID to update (0 to cancel): ");
            if (id == 0) {
                System.out.println("Cancelled.");
                return;
            }
            for (Rescue r : inShelter) {
                if (r.id() == id) {
                    rescue = r;
                }
            }
            if (rescue == null) {
                System.out.println("Rescue ID " + id + " is not in the shelter list. Try again.");
            }
        }
        String outcome = InputUtil.readChoice(scanner, "outcome " + OPEN_RESCUE_OUTCOMES, OPEN_RESCUE_OUTCOMES);
        if (outcome == null) {
            System.out.println("Update cancelled.");
            return;
        }
        if (daos.rescues().updateOutcome(rescue.id(), rescue.animalId(), outcome)) {
            System.out.println("SUCCESS: Rescue #" + rescue.id() + " marked " + outcome + ".");
            daos.logs().logAction(currentUser.id(), "RESCUE_OUTCOME_UPDATED",
                    "Updated Rescue #" + rescue.id() + " (Animal #" + rescue.animalId() + ") from IN_SHELTER to "
                            + outcome);
        } else {
            System.out.println("Update failed. Nothing was changed.");
        }
    }

    // ---------- Appointments ----------

    private void viewAppointments() {
        List<Appointment> all = daos.appointments().getAllAppointments();
        if (all.isEmpty()) {
            System.out.println("No appointments have been booked yet.");
        } else {
            AppointmentTable.print(all);
        }
    }

    private void updateAppointmentStatus() {
        List<Appointment> all = daos.appointments().getAllAppointments();
        if (all.isEmpty()) {
            System.out.println("No appointments have been booked yet.");
            return;
        }
        AppointmentTable.print(all);
        while (true) {
            int id = InputUtil.readInt(scanner, "Enter Appointment ID to update (0 to cancel): ");
            if (id == 0) {
                System.out.println("Cancelled.");
                return;
            }
            Optional<Appointment> found = all.stream().filter(a -> a.id() == id).findFirst();
            if (found.isEmpty()) {
                System.out.println("Appointment ID " + id + " does not exist. Try again.");
                continue;
            }
            Appointment appt = found.get();
            if (appt.status().equals("COMPLETED") || appt.status().equals("CANCELLED")) {
                System.out.println("Appointment #" + id + " is already " + appt.status() + " and can't be changed.");
                return;
            }
            String newStatus = InputUtil.readChoice(scanner, "new status " + APPOINTMENT_STATUSES,
                    APPOINTMENT_STATUSES);
            if (newStatus == null) {
                System.out.println("Update cancelled.");
                return;
            }
            if (newStatus.equals(appt.status())) {
                System.out.println("Appointment #" + id + " is already " + newStatus + ".");
                return;
            }
            if (daos.appointments().updateStatus(id, newStatus)) {
                System.out.println("SUCCESS: Appointment #" + id + " is now " + newStatus + ".");
                daos.logs().logAction(currentUser.id(), "APPOINTMENT_STATUS_UPDATED",
                        "Updated Appointment #" + id + " status from " + appt.status() + " to " + newStatus);
            } else {
                System.out.println("Update failed. Please try again.");
            }
            return;
        }
    }
}
