 [package models;

import enums.SpotType;

import java.util.Comparator;

/** Immutable spot identity. Natural order = lowest floor first, then lowest spot number. */
public record ParkingSpot(int floor, int number, SpotType type) implements Comparable<ParkingSpot> {
    private static final Comparator<ParkingSpot> ORDER =
            Comparator.comparingInt(ParkingSpot::floor).thenComparingInt(ParkingSpot::number);

    @Override
    public int compareTo(ParkingSpot other) {
        return ORDER.compare(this, other);
    }
}
