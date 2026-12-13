package com.sagiphayop.model;

public record VaccinationRecord(int id, String vaccineName, String batchNo, String dateGiven,
                                String nextDueDate, String administeredBy) { }
