package strategies;


import enums.VehicleType;

import java.time.Duration;

public interface IPricingStrategy {
    public long calculateFee(VehicleType vehicleType, Duration duration);
}
