package enums;

public enum VehicleType {
    BIKE(SpotType.COMPACT), CAR(SpotType.MEDIUM), TRUCK(SpotType.LARGE);

    private final SpotType spotType;

    VehicleType(SpotType spotType) { this.spotType = spotType; }

    public SpotType spotType() { return spotType; }
}
