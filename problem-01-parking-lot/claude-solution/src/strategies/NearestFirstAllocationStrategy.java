package strategies;

import models.ParkingSpot;

import java.util.Optional;
import java.util.SortedSet;

public class NearestFirstAllocationStrategy implements SpotAllocationStrategy {
    @Override
    public Optional<ParkingSpot> choose(SortedSet<ParkingSpot> available) {
        return available.isEmpty() ? Optional.empty() : Optional.of(available.first());
    }
}
