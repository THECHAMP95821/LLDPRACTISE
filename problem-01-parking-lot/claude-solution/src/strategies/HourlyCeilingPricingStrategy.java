package strategies;

import enums.VehicleType;
import models.FeeQuote;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;

/** Per-category hourly rate (paise), partial hours round up, minimum one hour. */
public class HourlyCeilingPricingStrategy implements PricingStrategy {
    private static final long SECONDS_PER_HOUR = 3600;
    private final Map<VehicleType, Long> ratePaisePerHour;

    public HourlyCeilingPricingStrategy(Map<VehicleType, Long> ratePaisePerHour) {
        EnumMap<VehicleType, Long> copy = new EnumMap<>(VehicleType.class);
        for (VehicleType t : VehicleType.values()) {
            Long rate = ratePaisePerHour.get(t);
            if (rate == null || rate < 0) throw new IllegalArgumentException("missing/negative rate for " + t);
            copy.put(t, rate);
        }
        this.ratePaisePerHour = Map.copyOf(copy);
    }

    public static HourlyCeilingPricingStrategy withDefaultRates() {
        return new HourlyCeilingPricingStrategy(Map.of(
                VehicleType.BIKE, 20_00L, VehicleType.CAR, 50_00L, VehicleType.TRUCK, 100_00L));
    }

    @Override public FeeQuote quote(VehicleType type, Instant entry, Instant exit) {
        Duration stay = Duration.between(entry, exit);
        long seconds = stay.getSeconds() + (stay.getNano() > 0 ? 1 : 0);
        long hours = Math.max(1, Math.floorDiv(seconds + SECONDS_PER_HOUR - 1, SECONDS_PER_HOUR));
        return new FeeQuote(Duration.ofHours(hours), Math.multiplyExact(hours, ratePaisePerHour.get(type)));
    }
}
