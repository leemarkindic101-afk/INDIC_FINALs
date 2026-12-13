package com.sagiphayop.dao;

/** Holds the single shared instance of every DAO so menus receive them together. */
public record Daos(UserDao users, ActivityLogDao logs, AnimalDao animals, OwnerDao owners,
                   BarangayDao barangays, VaccinationDao vaccinations, RescueDao rescues,
                   AppointmentDao appointments) { }
