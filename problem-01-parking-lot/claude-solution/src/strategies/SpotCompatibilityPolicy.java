package strategies;

import enums.SpotType;
import enums.VehicleType;

import java.util.List;

/** Spot types a vehicle may use, in order of preference. */
public interface SpotCompatibilityPolicy {
    List<SpotType> compatibleSpotTypes(VehicleType vehicleType);
}
