package strategies;

import enums.VehicleType;

import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;

/** Minimum 1 hour; any partial hour rounds up. Rates are per hour in minor units. */
public class HourlyCeilingPricingStrategy implements PricingStrategy {
    private static final long SECONDS_PER_HOUR = 3600L;
    private final Map<VehicleType, Long> hourlyRates;

    public HourlyCeilingPricingStrategy(Map<VehicleType, Long> hourlyRates) {
        this.hourlyRates = new EnumMap<>(VehicleType.class);
        for (VehicleType t : VehicleType.values()) {
            Long rate = hourlyRates.get(t);
            if (rate == null || rate < 0) {
                throw new IllegalArgumentException("Missing or negative hourly rate for " + t);
            }
            this.hourlyRates.put(t, rate);
        }
    }

    @Override
    public long calculateFee(VehicleType vehicleType, Duration parked) {
        long seconds = parked.getSeconds() + (parked.getNano() > 0 ? 1 : 0);
        long hours = Math.max(1L, (seconds + SECONDS_PER_HOUR - 1) / SECONDS_PER_HOUR);
        return Math.multiplyExact(hours, hourlyRates.get(vehicleType));
    }
}
