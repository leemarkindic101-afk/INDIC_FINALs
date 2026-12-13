package com.sagiphayop.model;

import java.util.List;

public record Owner(int id, String fullName, String contactNo, String address, String barangay, String status) {
    public static final List<String> STATUSES = List.of("ACTIVE", "INACTIVE");
}
