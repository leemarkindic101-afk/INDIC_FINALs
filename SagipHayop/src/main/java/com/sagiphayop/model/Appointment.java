package com.sagiphayop.model;

/** A booked clinic appointment. Status: PENDING, CONFIRMED, COMPLETED, CANCELLED. */
public record Appointment(int id, int userId, String ownerName, String petName, String species,
                          String service, String date, String timeSlot, String status) { }
