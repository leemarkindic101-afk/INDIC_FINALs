package com.sagiphayop.model;

import java.util.List;

/** An animal record (stray or owned). ownerId is 0 when the animal has no owner. */
public record Animal(int id, String name, String species, String breed, String sex,
                     String approxAge, String color, String status, int ownerId, String ownerName) {
    public static final List<String> SPECIES = List.of("DOG", "CAT", "OTHER");
    public static final List<String> SEXES = List.of("MALE", "FEMALE", "UNKNOWN");
    public static final List<String> NEW_STATUSES = List.of("STRAY", "IN_SHELTER", "OWNED");
    public static final List<String> STATUSES =
            List.of("STRAY", "IN_SHELTER", "OWNED", "ADOPTED", "RELEASED", "DECEASED");
}
