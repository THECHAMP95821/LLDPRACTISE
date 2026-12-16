package models;

import enums.SpotType;

public record FloorLayout(int floor, int small, int medium, int large) {
    public FloorLayout {
        if (floor < 0 || small < 0 || medium < 0 || large < 0) {
            throw new IllegalArgumentException("Floor and spot counts must be non-negative");
        }
    }

    public int countOf(SpotType type) {
        return switch (type) {
            case SMALL -> small;
            case MEDIUM -> medium;
            case LARGE -> large;
        };
    }
}
