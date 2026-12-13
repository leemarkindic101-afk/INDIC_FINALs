package com.sagiphayop.model;

import java.util.List;

public record Rescue(int id, int animalId, String animalName, String species, String dateRescued,
                     String barangay, String location, String notes, String outcome, String handledBy) {
    public static final List<String> OUTCOMES = List.of("IN_SHELTER", "ADOPTED", "RELEASED", "DECEASED");
}
