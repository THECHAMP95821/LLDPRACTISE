package strategies;

import enums.VehicleType;
import models.FeeQuote;
import java.time.Instant;

public interface PricingStrategy {
    /** Pure function; exit is guaranteed by the caller to be >= entry. */
    FeeQuote quote(VehicleType type, Instant entry, Instant exit);
}
