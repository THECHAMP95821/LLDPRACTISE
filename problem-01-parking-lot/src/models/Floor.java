package models;

import enums.SpotType;

public record Floor(int floor, int small, int medium, int large) {

    public int countOf(SpotType type){
        return switch(type){
            case SpotType.SMALL -> small;
            case SpotType.MEDIUM -> medium;
            case SpotType.LARGE -> large;
        };
    }
}
