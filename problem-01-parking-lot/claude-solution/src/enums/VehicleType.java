package enums;

/** Each vehicle category maps 1:1 to the only spot type it may occupy. */
public enum VehicleType {
    BIKE(SpotType.COMPACT),
    CAR(SpotType.MEDIUM),
    TRUCK(SpotType.LARGE);

    private final SpotType requiredSpotType;

    VehicleType(SpotType requiredSpotType) { this.requiredSpotType = requiredSpotType; }

    public SpotType requiredSpotType() { return requiredSpotType; }
}
