package strategies;

import enums.VehicleType;
import java.time.Instant;

public interface PricingStrategy {
    record Fee(long billedHours, long amountPaise) { }

    Fee calculate(VehicleType type, Instant entry, Instant exit);
}
