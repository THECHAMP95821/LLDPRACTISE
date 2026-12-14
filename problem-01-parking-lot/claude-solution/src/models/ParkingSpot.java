package models;

import enums.SpotType;
import java.util.Comparator;
import java.util.Objects;

/** Immutable identity of a physical spot. Occupancy is NOT stored here; the repository owns it. */
public record ParkingSpot(int floor, int number, SpotType type) implements Comparable<ParkingSpot> {
    private static final Comparator<ParkingSpot> NEAREST_FIRST =
            Comparator.comparingInt(ParkingSpot::floor).thenComparing(ParkingSpot::number).reversed();

    public ParkingSpot {
        Objects.requireNonNull(type, "spot type");
        if (floor < 1 || number < 1) throw new IllegalArgumentException("floor and number must be >= 1");
    }

    /** Natural order = nearest first (lowest floor, then lowest number). */
    @Override public int compareTo(ParkingSpot o) { return NEAREST_FIRST.compare(this, o); }
}
