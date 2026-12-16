package strategies;

import enums.VehicleType;

import java.time.Duration;

public interface PricingStrategy {
    /** @return fee in minor currency units. */
    long calculateFee(VehicleType vehicleType, Duration parked);
}
