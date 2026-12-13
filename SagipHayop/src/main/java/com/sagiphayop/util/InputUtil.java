package com.sagiphayop.util;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

/** Shared console input helpers. None of them throw on bad input; they re-prompt instead. */
public final class InputUtil {
    private InputUtil() { }

    /** Re-prompts until the user enters a whole number. */
    public static int readInt(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a number.");
            }
        }
    }

    /** Required text of 1..maxLen characters. Returns null if the user enters 0 to cancel. */
    public static String readRequired(Scanner scanner, String label, int maxLen) {
        while (true) {
            System.out.print(label + " (0 to cancel): ");
            String value = scanner.nextLine().trim();
            if (value.equals("0")) {
                return null;
            }
            if (!value.isEmpty() && value.length() <= maxLen) {
                return value;
            }
            System.out.println("Please enter 1-" + maxLen + " characters.");
        }
    }

    /** Optional text; pressing Enter returns the default. */
    public static String readOptional(Scanner scanner, String label, String defaultValue) {
        System.out.print(label + " (Enter for " + defaultValue + "): ");
        String value = scanner.nextLine().trim();
        return value.isEmpty() ? defaultValue : value;
    }

    /** Optional search filter; blank returns null (meaning "skip this filter"). */
    public static String readFilter(Scanner scanner, String label) {
        System.out.print(label + " (Enter to skip): ");
        String value = scanner.nextLine().trim();
        return value.isEmpty() ? null : value;
    }

    /** Typed choice from a list (case-insensitive). Returns null if the user enters 0 to cancel. */
    public static String readChoice(Scanner scanner, String label, List<String> valid) {
        while (true) {
            System.out.print("Enter " + label + " (0 to cancel): ");
            String value = scanner.nextLine().trim().toUpperCase();
            if (value.equals("0")) {
                return null;
            }
            if (valid.contains(value)) {
                return value;
            }
            System.out.println("Invalid choice. Choose from: " + valid);
        }
    }

    /** Typed choice used as an optional filter; blank returns null, an invalid entry re-prompts. */
    public static String readOptionalChoice(Scanner scanner, String label, List<String> valid) {
        while (true) {
            System.out.print(label + " " + valid + " (Enter to skip): ");
            String value = scanner.nextLine().trim().toUpperCase();
            if (value.isEmpty()) {
                return null;
            }
            if (valid.contains(value)) {
                return value;
            }
            System.out.println("Invalid choice. Choose from: " + valid);
        }
    }

    /** Date as yyyy-MM-dd. Enter returns the default. min/max (inclusive) may be null. */
    public static LocalDate readDate(Scanner scanner, String label, LocalDate defaultValue,
                                     LocalDate min, LocalDate max) {
        while (true) {
            System.out.print(label + " [yyyy-MM-dd, Enter for " + defaultValue + "]: ");
            String value = scanner.nextLine().trim();
            if (value.isEmpty()) {
                return defaultValue;
            }
            try {
                LocalDate date = LocalDate.parse(value);
                if (min != null && date.isBefore(min)) {
                    System.out.println("Date cannot be before " + min + ".");
                } else if (max != null && date.isAfter(max)) {
                    System.out.println("Date cannot be after " + max + ".");
                } else {
                    return date;
                }
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date. Use the format yyyy-MM-dd, e.g. 2026-11-11.");
            }
        }
    }

    public static boolean confirm(Scanner scanner, String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim().equalsIgnoreCase("Y");
    }
}
