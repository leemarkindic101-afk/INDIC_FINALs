package com.sagiphayop.util;

import com.sagiphayop.model.Adoption;
import com.sagiphayop.model.Animal;
import com.sagiphayop.model.Owner;
import com.sagiphayop.model.Rescue;

import java.util.ArrayList;
import java.util.List;

/** Aligned console tables built with string formatters. */
public final class Tables {
    private Tables() { }

    public static void print(String[] headers, int[] widths, List<String[]> rows, String noun) {
        StringBuilder fmt = new StringBuilder();
        int total = 0;
        for (int i = 0; i < widths.length; i++) {
            fmt.append(i == 0 ? "" : " | ").append("%-").append(widths[i]).append("s");
            total += widths[i] + (i == 0 ? 0 : 3);
        }
        fmt.append("%n");
        String line = "-".repeat(total);
        System.out.println(line);
        System.out.printf(fmt.toString(), (Object[]) headers);
        System.out.println(line);
        for (String[] row : rows) {
            Object[] cells = new Object[row.length];
            for (int i = 0; i < row.length; i++) {
                cells[i] = cut(row[i], widths[i]);
            }
            System.out.printf(fmt.toString(), cells);
        }
        System.out.println(line);
        System.out.println("Total: " + rows.size() + " " + noun);
    }

    public static void printAnimals(List<Animal> animals) {
        List<String[]> rows = new ArrayList<>();
        for (Animal a : animals) {
            rows.add(new String[]{String.valueOf(a.id()), a.name(), a.species(), a.breed(), a.sex(),
                    a.approxAge(), a.color(), a.status(), a.ownerName()});
        }
        print(new String[]{"ID", "Name", "Species", "Breed", "Sex", "Age", "Color", "Status", "Owner"},
                new int[]{4, 12, 7, 12, 7, 10, 9, 11, 16}, rows, "animal(s)");
    }

    public static void printOwners(List<Owner> owners) {
        List<String[]> rows = new ArrayList<>();
        for (Owner o : owners) {
            rows.add(new String[]{String.valueOf(o.id()), o.fullName(), o.contactNo(), o.address(),
                    o.barangay(), o.status()});
        }
        print(new String[]{"ID", "Full Name", "Contact", "Address", "Barangay", "Status"},
                new int[]{4, 20, 15, 22, 16, 8}, rows, "owner(s)");
    }

    public static void printRescues(List<Rescue> rescues) {
        List<String[]> rows = new ArrayList<>();
        for (Rescue r : rescues) {
            rows.add(new String[]{String.valueOf(r.id()), r.animalName().isEmpty()
                    ? "#" + r.animalId() : r.animalName(), r.species(), r.dateRescued(), r.barangay(),
                    r.location(), r.outcome(), r.handledBy()});
        }
        print(new String[]{"ID", "Animal", "Species", "Date", "Barangay", "Location", "Outcome", "Handled By"},
                new int[]{4, 12, 7, 10, 14, 20, 10, 12}, rows, "rescue(s)");
    }

    public static void printAdoptions(List<Adoption> adoptions) {
        List<String[]> rows = new ArrayList<>();
        for (Adoption a : adoptions) {
            rows.add(new String[]{String.valueOf(a.id()), a.animalName().isEmpty()
                    ? "#" + a.animalId() : a.animalName(), a.species(), a.adopterName(), a.dateAdopted(),
                    a.approvedBy(), a.notes()});
        }
        print(new String[]{"ID", "Animal", "Species", "Adopter", "Date", "Approved By", "Follow-up Notes"},
                new int[]{4, 12, 7, 20, 10, 12, 22}, rows, "adoption(s)");
    }

    private static String cut(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max - 2) + "..";
    }
}
