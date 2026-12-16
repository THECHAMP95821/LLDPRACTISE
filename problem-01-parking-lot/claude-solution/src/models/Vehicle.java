package models;

import enums.VehicleType;

import java.util.Locale;

public record Vehicle(String licensePlate, VehicleType type) {
    public Vehicle {
        if (licensePlate == null || licensePlate.isBlank()) {
            throw new IllegalArgumentException("License plate must not be blank");
        }
        if (type == null) {
            throw new IllegalArgumentException("Vehicle type must not be null");
        }
        licensePlate = licensePlate.trim().toUpperCase(Locale.ROOT);
    }
}
