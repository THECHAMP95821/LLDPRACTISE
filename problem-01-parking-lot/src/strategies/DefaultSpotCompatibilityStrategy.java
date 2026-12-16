package strategies;

import enums.SpotType;
import enums.VehicleType;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class DefaultSpotCompatibilityStrategy implements ISpotCompatibilityStrategy {

    private static final Map<VehicleType, List<SpotType>> COMPATIBLE = new EnumMap<>(VehicleType.class);

    static {
        COMPATIBLE.put(VehicleType.BIKE, List.of(SpotType.SMALL));
        COMPATIBLE.put(VehicleType.CAR, List.of(SpotType.MEDIUM));
        COMPATIBLE.put(VehicleType.TRUCK, List.of(SpotType.LARGE));
    }

    @Override
    public List<SpotType> compatibleSpotTypes(VehicleType vehicleType) {
        return COMPATIBLE.get(vehicleType);
    }
}
