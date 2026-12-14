package models;

import enums.VehicleType;
import java.util.Locale;
import java.util.Objects;

/** Immutable. License plate is normalised (trim + upper-case) so "ka01 " and "KA01" are the same vehicle. */
public record Vehicle(String licensePlate, VehicleType type) {
    public Vehicle {
        Objects.requireNonNull(type, "vehicle type");
        Objects.requireNonNull(licensePlate, "license plate");
        licensePlate = licensePlate.trim().toUpperCase(Locale.ROOT);
        if (licensePlate.isEmpty()) throw new IllegalArgumentException("license plate must not be blank");
    }
}
