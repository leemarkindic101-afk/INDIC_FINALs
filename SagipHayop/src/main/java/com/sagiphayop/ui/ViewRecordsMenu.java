package com.sagiphayop.ui;

import com.sagiphayop.dao.Daos;
import com.sagiphayop.model.Animal;
import com.sagiphayop.model.Owner;
import com.sagiphayop.model.Rescue;
import com.sagiphayop.model.VaccinationRecord;
import com.sagiphayop.util.InputUtil;
import com.sagiphayop.util.Tables;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/** READ features for staff: search/filter, vaccination history, rescues and adoptions. No SQL here. */
public class ViewRecordsMenu {
    private static final int DUE_SOON_DAYS = 30;

    private final Daos daos;
    private final Scanner scanner;

    public ViewRecordsMenu(Daos daos, Scanner scanner) {
        this.daos = daos;
        this.scanner = scanner;
    }

    public void show() {
        boolean running = true;
        while (running) {
            System.out.println("\n--- VIEW / SEARCH RECORDS ---");
            System.out.println("1. Search Animals");
            System.out.println("2. Search Owners");
            System.out.println("3. View Vaccination History");
            System.out.println("4. View Rescue Records by Status");
            System.out.println("5. View Adoptions");
            System.out.println("0. Back");
            int choice = InputUtil.readInt(scanner, "Choose: ");
            switch (choice) {
                case 1 -> searchAnimals();
                case 2 -> searchOwners();
                case 3 -> viewVaccinationHistory();
                case 4 -> viewRescues();
                case 5 -> viewAdoptions();
                case 0 -> running = false;
                default -> System.out.println("Invalid choice. Please select 0-5.");
            }
        }
    }

    // ---------- Feature 1: search and filter ----------

    private void searchAnimals() {
        System.out.println("\n--- Search Animals (leave a filter blank to skip it) ---");
        String name = InputUtil.readFilter(scanner, "Name contains");
        String species = InputUtil.readOptionalChoice(scanner, "Species", Animal.SPECIES);
        String barangay = InputUtil.readFilter(scanner, "Barangay contains");
        String status = InputUtil.readOptionalChoice(scanner, "Status", Animal.STATUSES);
        List<Animal> results = daos.animals().searchAnimals(name, species, barangay, status);
        if (results.isEmpty()) {
            System.out.println("No animals match those filters.");
        } else {
            Tables.printAnimals(results);
        }
    }

    private void searchOwners() {
        System.out.println("\n--- Search Owners (leave a filter blank to skip it) ---");
        String name = InputUtil.readFilter(scanner, "Name contains");
        String barangay = InputUtil.readFilter(scanner, "Barangay contains");
        String status = InputUtil.readOptionalChoice(scanner, "Status", Owner.STATUSES);
        List<Owner> results = daos.owners().searchOwners(name, barangay, status);
        if (results.isEmpty()) {
            System.out.println("No owners match those filters.");
        } else {
            Tables.printOwners(results);
        }
    }

    // ---------- Feature 2: vaccination history ----------

    private void viewVaccinationHistory() {
        List<Animal> animals = daos.animals().getAllAnimals();
        if (animals.isEmpty()) {
            System.out.println("No animals registered yet.");
            return;
        }
        Tables.printAnimals(animals);
        Animal animal = null;
        while (animal == null) {
            int id = InputUtil.readInt(scanner, "Enter Animal ID to view history (0 to cancel): ");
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
        String who = animal.name().isEmpty() ? "unnamed " + animal.species() : animal.name();
        System.out.println("\nVaccination history for Animal #" + animal.id() + " (" + who + ")");

        List<VaccinationRecord> history = daos.vaccinations().getHistoryByAnimal(animal.id());
        if (history.isEmpty()) {
            System.out.println("No vaccination records. Status: NOT VACCINATED");
            return;
        }
        List<String[]> rows = new ArrayList<>();
        for (int i = 0; i < history.size(); i++) {
            VaccinationRecord v = history.get(i);
            // only the latest dose decides whether a booster is overdue
            String flag = i == 0 ? flagFor(v.nextDueDate()) : "-";
            rows.add(new String[]{String.valueOf(v.id()), v.vaccineName(), v.batchNo(), v.dateGiven(),
                    v.nextDueDate().isEmpty() ? "N/A" : v.nextDueDate(), v.administeredBy(), flag});
        }
        Tables.print(new String[]{"ID", "Vaccine", "Batch", "Date Given", "Next Due", "Given By", "Booster Flag"},
                new int[]{4, 14, 10, 10, 10, 12, 20}, rows, "dose(s)");

        VaccinationRecord latest = history.get(0);
        String latestFlag = flagFor(latest.nextDueDate());
        System.out.println("Latest dose: " + latest.dateGiven() + "  |  Next due: "
                + (latest.nextDueDate().isEmpty() ? "N/A" : latest.nextDueDate()) + "  |  " + latestFlag);
        if (latestFlag.startsWith("OVERDUE")) {
            System.out.println("*** WARNING: This animal's booster is OVERDUE. Schedule a vaccination. ***");
        }
    }

    /** OVERDUE if the due date has passed, DUE SOON within 30 days, otherwise OK. */
    private String flagFor(String nextDue) {
        if (nextDue == null || nextDue.isBlank()) {
            return "N/A";
        }
        try {
            long days = ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(nextDue));
            if (days < 0) {
                return "OVERDUE (" + (-days) + " days)";
            }
            if (days <= DUE_SOON_DAYS) {
                return "DUE SOON (" + days + " days)";
            }
            return "OK";
        } catch (DateTimeParseException e) {
            return "N/A";
        }
    }

    // ---------- Feature 3: rescues and adoptions ----------

    private void viewRescues() {
        System.out.println("\nView rescues by status:");
        System.out.println("  1. In shelter");
        System.out.println("  2. Adopted");
        System.out.println("  3. Released");
        System.out.println("  4. Deceased");
        System.out.println("  5. All");
        System.out.println("  0. Back");
        String outcome;
        while (true) {
            int c = InputUtil.readInt(scanner, "Choose: ");
            if (c == 0) {
                return;
            }
            if (c >= 1 && c <= 4) {
                outcome = Rescue.OUTCOMES.get(c - 1);
                break;
            }
            if (c == 5) {
                outcome = null;
                break;
            }
            System.out.println("Invalid choice. Enter a number from 0 to 5.");
        }
        List<Rescue> rescues = daos.rescues().getRescues(outcome);
        if (rescues.isEmpty()) {
            System.out.println("No rescue records" + (outcome == null ? "." : " with status " + outcome + "."));
        } else {
            Tables.printRescues(rescues);
        }
    }

    private void viewAdoptions() {
        var adoptions = daos.rescues().getAllAdoptions();
        if (adoptions.isEmpty()) {
            System.out.println("No adoptions have been recorded yet.");
        } else {
            Tables.printAdoptions(adoptions);
        }
    }
}
