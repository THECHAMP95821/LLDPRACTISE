package models;

import enums.SpotType;

/** Immutable. Natural order = nearest first (floor, then number). */
public record ParkingSpot(int floor, int number, SpotType type) implements Comparable<ParkingSpot> {
    @Override
    public int compareTo(ParkingSpot o) {
        return floor != o.floor ? Integer.compare(floor, o.floor) : Integer.compare(number, o.number);
    }
}
