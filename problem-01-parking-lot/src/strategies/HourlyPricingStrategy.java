package strategies;

import enums.VehicleType;

import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;

public class HourlyPricingStrategy implements IPricingStrategy{

    private static final long SECONDS_PER_HOUR = 3600L;
    private static final Map<VehicleType, Long> HOURLY_RATES = new EnumMap<>(VehicleType.class);

    static {
        HOURLY_RATES.put(VehicleType.BIKE, 20L);
        HOURLY_RATES.put(VehicleType.CAR, 50L);
        HOURLY_RATES.put(VehicleType.TRUCK, 100L);
    }

    @Override
    public long calculateFee(VehicleType vehicleType, Duration parked) {
        long seconds = parked.getSeconds() ;
        long hours = Math.max(1L, (seconds + SECONDS_PER_HOUR - 1) / SECONDS_PER_HOUR);
        return Math.multiplyExact(hours, HOURLY_RATES.get(vehicleType));
    }
}
