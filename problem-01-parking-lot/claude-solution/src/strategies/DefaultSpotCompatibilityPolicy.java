package strategies;

import enums.SpotType;
import enums.VehicleType;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class DefaultSpotCompatibilityPolicy implements SpotCompatibilityPolicy {
    private final Map<VehicleType, List<SpotType>> mapping = new EnumMap<>(VehicleType.class);

    public DefaultSpotCompatibilityPolicy() {
        mapping.put(VehicleType.BIKE, List.of(SpotType.SMALL));
        mapping.put(VehicleType.CAR, List.of(SpotType.MEDIUM));
        mapping.put(VehicleType.TRUCK, List.of(SpotType.LARGE));
    }

    @Override
    public List<SpotType> compatibleSpotTypes(VehicleType vehicleType) {
        return mapping.get(vehicleType);
    }
}
