package com.sagiphayop.ui;

import com.sagiphayop.dao.Daos;
import com.sagiphayop.model.Animal;
import com.sagiphayop.model.Owner;
import com.sagiphayop.model.Rescue;
import com.sagiphayop.model.User;
import com.sagiphayop.util.InputUtil;
import com.sagiphayop.util.Tables;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

/** CREATE features for staff: owners, animals, vaccinations, rescues and adoptions. No SQL here. */
public class CreateRecordsMenu {
    private final Daos daos;
    private final Scanner scanner;
    private final User currentUser;

    public CreateRecordsMenu(Daos daos, Scanner scanner, User currentUser) {
        this.daos = daos;
        this.scanner = scanner;
        this.currentUser = currentUser;
    }

    public void show() {
        boolean running = true;
        while (running) {
            System.out.println("\n--- CREATE RECORDS ---");
            System.out.println("1. Register Pet Owner");
            System.out.println("2. Register Pet / Stray Animal");
            System.out.println("3. Record Rabies Vaccination");
            System.out.println("4. Log Stray Rescue");
            System.out.println("5. Record Adoption");
            System.out.println("0. Back");
            int choice = InputUtil.readInt(scanner, "Choose: ");
            switch (choice) {
                case 1 -> registerOwner();
                case 2 -> registerAnimal(null);
                case 3 -> recordVaccination();
                case 4 -> logRescue();
                case 5 -> recordAdoption();
                case 0 -> running = false;
                default -> System.out.println("Invalid choice. Please select 0-5.");
            }
        }
    }

    // ---------- Feature 1: pet owner ----------

    private void registerOwner() {
        System.out.println("\n--- Register Pet Owner ---");
        String name = InputUtil.readRequired(scanner, "Full name", 60);
        if (name == null) {
            System.out.println("Registration cancelled.");
            return;
        }
        String contact = readContactNumber();
        if (contact == null) {
            System.out.println("Registration cancelled.");
            return;
        }
        String address = InputUtil.readRequired(scanner, "Address", 100);
        if (address == null) {
            System.out.println("Registration cancelled.");
            return;
        }
        String barangay = InputUtil.readRequired(scanner, "Barangay", 40);
        if (barangay == null) {
            System.out.println("Registration cancelled.");
            return;
        }
        int barangayId = daos.barangays().findOrCreate(barangay);
        if (barangayId < 0) {
            System.out.println("Could not save the barangay. Please try again.");
            return;
        }
        int ownerId = daos.owners().addOwner(name, contact, address, barangayId);
        if (ownerId < 0) {
            System.out.println("Registration failed. Please try again.");
            return;
        }
        System.out.println("SUCCESS: Owner #" + ownerId + " (" + name + ") registered.");
        daos.logs().logAction(currentUser.id(), "OWNER_REGISTERED",
                "Registered Owner #" + ownerId + " (" + name + "), Barangay " + barangay);
    }

    private String readContactNumber() {
        while (true) {
            System.out.print("Contact number (0 to cancel): ");
            String contact = scanner.nextLine().trim();
            if (contact.equals("0")) {
                return null;
            }
            if (contact.matches("[0-9+\\- ]{7,15}")) {
                return contact;
            }
            System.out.println("Enter 7-15 characters using digits, +, - or spaces.");
        }
    }

    // ---------- Feature 2: animal ----------

    /**
     * Registers an animal. When forcedStatus is not null the status prompt is skipped (used by the
     * rescue flow). Returns the new animal ID, or -1 if cancelled or failed.
     */
    private int registerAnimal(String forcedStatus) {
        System.out.println("\n--- Register Pet / Stray Animal ---");
        System.out.print("Animal name (Enter if unnamed, 0 to cancel): ");
        String name = scanner.nextLine().trim();
        if (name.equals("0")) {
            System.out.println("Registration cancelled.");
            return -1;
        }
        String species = InputUtil.readChoice(scanner, "species " + Animal.SPECIES, Animal.SPECIES);
        if (species == null) {
            System.out.println("Registration cancelled.");
            return -1;
        }
        String breed = InputUtil.readOptional(scanner, "Breed", "Unknown");
        String sex = InputUtil.readChoice(scanner, "sex " + Animal.SEXES, Animal.SEXES);
        if (sex == null) {
            System.out.println("Registration cancelled.");
            return -1;
        }
        String age = InputUtil.readOptional(scanner, "Approximate age (e.g. 2 years)", "Unknown");
        String color = InputUtil.readOptional(scanner, "Color", "Unknown");

        String status = forcedStatus;
        Integer ownerId = null;
        if (status == null) {
            status = InputUtil.readChoice(scanner, "status " + Animal.NEW_STATUSES, Animal.NEW_STATUSES);
            if (status == null) {
                System.out.println("Registration cancelled.");
                return -1;
            }
            if (status.equals("OWNED")) {
                Owner owner = pickOwner("Enter the Owner ID of this animal (0 to cancel): ");
                if (owner == null) {
                    System.out.println("Registration cancelled.");
                    return -1;
                }
                ownerId = owner.id();
            }
        }
        int id = daos.animals().addAnimal(name, species, breed, sex, age, color, status, ownerId);
        if (id < 0) {
            System.out.println("Registration failed. Please try again.");
            return -1;
        }
        System.out.println("SUCCESS: Animal #" + id + " registered as " + status + ".");
        daos.logs().logAction(currentUser.id(), "ANIMAL_REGISTERED",
                "Registered Animal #" + id + " (" + (name.isEmpty() ? "unnamed" : name) + ", " + species
                        + ") as " + status);
        return id;
    }

    // ---------- Feature 3: vaccination ----------

    private void recordVaccination() {
        System.out.println("\n--- Record Rabies Vaccination ---");
        Animal animal = pickAnimal("Enter Animal ID to vaccinate (0 to cancel): ");
        if (animal == null) {
            return;
        }
        String vaccine = InputUtil.readOptional(scanner, "Vaccine name", "Anti-Rabies");
        String batch = InputUtil.readOptional(scanner, "Batch number", "N/A");
        LocalDate today = LocalDate.now();
        LocalDate given = InputUtil.readDate(scanner, "Date given", today, null, today);
        LocalDate nextDue = InputUtil.readDate(scanner, "Next due date", given.plusYears(1),
                given.plusDays(1), null);
        if (daos.vaccinations().recordVaccination(animal.id(), vaccine, batch, given.toString(),
                nextDue.toString(), currentUser.id())) {
            System.out.println("SUCCESS: Vaccination recorded for Animal #" + animal.id()
                    + ". Next due: " + nextDue + ".");
            daos.logs().logAction(currentUser.id(), "VACCINATION_RECORDED",
                    "Vaccinated Animal #" + animal.id() + " (" + label(animal) + ") with " + vaccine
                            + " - Batch " + batch + ", next due " + nextDue);
        } else {
            System.out.println("Could not record the vaccination. Please try again.");
        }
    }

    // ---------- Feature 4a: rescue ----------

    private void logRescue() {
        System.out.println("\n--- Log Stray Rescue ---");
        int animalId;
        if (InputUtil.confirm(scanner, "Is the rescued animal already registered? (Y/N): ")) {
            Animal picked = pickAnimal("Enter Animal ID (0 to cancel): ");
            if (picked == null) {
                return;
            }
            animalId = picked.id();
        } else {
            System.out.println("Register the rescued animal first:");
            animalId = registerAnimal("STRAY");
            if (animalId < 0) {
                System.out.println("Rescue not logged.");
                return;
            }
        }
        Optional<Animal> found = daos.animals().findById(animalId);
        String animalLabel = found.map(this::label).orElse("#" + animalId);

        LocalDate today = LocalDate.now();
        LocalDate dateRescued = InputUtil.readDate(scanner, "Date rescued", today, null, today);
        String barangay = InputUtil.readRequired(scanner, "Barangay where the animal was found", 40);
        if (barangay == null) {
            System.out.println("Rescue not logged.");
            return;
        }
        String location = InputUtil.readOptional(scanner, "Specific location", "Not specified");
        String notes = InputUtil.readOptional(scanner, "Condition notes", "None");

        int barangayId = daos.barangays().findOrCreate(barangay);
        int rescueId = daos.rescues().logRescue(animalId, barangayId, dateRescued.toString(), location,
                notes, currentUser.id());
        if (rescueId < 0) {
            System.out.println("Could not log the rescue. Please try again.");
            return;
        }
        System.out.println("SUCCESS: Rescue #" + rescueId + " logged. Animal is now IN_SHELTER.");
        daos.logs().logAction(currentUser.id(), "RESCUE_LOGGED",
                "Logged Rescue #" + rescueId + " of Animal #" + animalId + " (" + animalLabel
                        + ") found in Barangay " + barangay);
    }

    // ---------- Feature 4b: adoption ----------

    private void recordAdoption() {
        System.out.println("\n--- Record Adoption ---");
        List<Rescue> inShelter = daos.rescues().getRescues("IN_SHELTER");
        if (inShelter.isEmpty()) {
            System.out.println("There are no rescued animals waiting in the shelter.");
            return;
        }
        Tables.printRescues(inShelter);
        Rescue rescue = null;
        while (rescue == null) {
            int id = InputUtil.readInt(scanner, "Enter Rescue ID being adopted (0 to cancel): ");
            if (id == 0) {
                System.out.println("Adoption cancelled.");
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
        Owner adopter = pickOwner("Enter the adopter's Owner ID (0 to cancel): ");
        if (adopter == null) {
            System.out.println("Adoption cancelled.");
            return;
        }
        LocalDate today = LocalDate.now();
        LocalDate dateAdopted = InputUtil.readDate(scanner, "Date adopted", today, null, today);
        String notes = InputUtil.readOptional(scanner, "Follow-up notes", "None");

        String animalLabel = rescue.animalName().isEmpty() ? "#" + rescue.animalId() : rescue.animalName();
        System.out.println("\nPlease review:");
        System.out.println("  Animal  : " + animalLabel + " (" + rescue.species() + ")");
        System.out.println("  Adopter : " + adopter.fullName() + " (Owner #" + adopter.id() + ")");
        System.out.println("  Date    : " + dateAdopted);
        if (!InputUtil.confirm(scanner, "Confirm adoption? (Y/N): ")) {
            System.out.println("Adoption cancelled.");
            return;
        }
        int adoptionId = daos.rescues().createAdoption(rescue.id(), rescue.animalId(), adopter.id(),
                dateAdopted.toString(), currentUser.id(), notes);
        if (adoptionId < 0) {
            System.out.println("Could not record the adoption. Nothing was changed.");
            return;
        }
        System.out.println("SUCCESS: Adoption #" + adoptionId + " recorded. Rescue #" + rescue.id()
                + " is now ADOPTED.");
        daos.logs().logAction(currentUser.id(), "ADOPTION_CREATED",
                "Adopted Animal #" + rescue.animalId() + " (" + animalLabel + ") to Owner #"
                        + adopter.id() + " (" + adopter.fullName() + ") via Rescue #" + rescue.id());
    }

    // ---------- Pickers ----------

    private Animal pickAnimal(String prompt) {
        List<Animal> animals = daos.animals().getAllAnimals();
        if (animals.isEmpty()) {
            System.out.println("No animals registered yet. Register one first.");
            return null;
        }
        Tables.printAnimals(animals);
        while (true) {
            int id = InputUtil.readInt(scanner, prompt);
            if (id == 0) {
                System.out.println("Cancelled.");
                return null;
            }
            for (Animal a : animals) {
                if (a.id() == id) {
                    return a;
                }
            }
            System.out.println("Animal ID " + id + " does not exist. Try again.");
        }
    }

    private Owner pickOwner(String prompt) {
        List<Owner> owners = daos.owners().getAllOwners();
        if (owners.isEmpty()) {
            System.out.println("No owners registered yet. Register an owner first.");
            return null;
        }
        Tables.printOwners(owners);
        while (true) {
            int id = InputUtil.readInt(scanner, prompt);
            if (id == 0) {
                return null;
            }
            for (Owner o : owners) {
                if (o.id() == id) {
                    return o;
                }
            }
            System.out.println("Owner ID " + id + " does not exist. Try again.");
        }
    }

    private String label(Animal a) {
        return a.name().isEmpty() ? "unnamed " + a.species() : a.name();
    }
}
