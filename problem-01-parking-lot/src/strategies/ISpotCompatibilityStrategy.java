package strategies;

import enums.SpotType;
import enums.VehicleType;

import java.util.List;

public interface ISpotCompatibilityStrategy {
    // Spot types this vehicle may use, in order of preference
    List<SpotType> compatibleSpotTypes(VehicleType vehicleType);
}
