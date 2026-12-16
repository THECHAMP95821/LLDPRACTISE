package strategies;

import enums.VehicleType;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/** Rate per hour in paise; partial hour rounds up; minimum 1 hour. */
public class HourlyPricingStrategy implements PricingStrategy {
    private final Map<VehicleType, Long> ratePerHour = Map.of(
            VehicleType.BIKE, 2000L, VehicleType.CAR, 5000L, VehicleType.TRUCK, 10000L);

    @Override
    public Fee calculate(VehicleType type, Instant entry, Instant exit) {
        long seconds = Duration.between(entry, exit).getSeconds();
        long hours = Math.max(1, (seconds + 3599) / 3600);   // ceiling division
        return new Fee(hours, hours * ratePerHour.get(type));
    }
}
