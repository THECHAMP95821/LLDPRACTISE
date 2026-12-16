package models;

import enums.SpotType;

import java.util.Comparator;

public record Spot(int floor, int number, SpotType spotType) implements Comparable<Spot> {

    private static final Comparator<Spot>nearestFirst = Comparator.comparingInt(Spot::floor)
                                                                .thenComparingInt(Spot::number);

    @Override
    public int compareTo(Spot other) {
        return nearestFirst.compare(this, other);
    }
}
