package strategies;

import models.ParkingSpot;
import java.util.NavigableSet;
import java.util.Optional;

public class NearestFirstStrategy implements SpotAllocationStrategy {
    @Override
    public Optional<ParkingSpot> select(NavigableSet<ParkingSpot> freeSpots) {
        return freeSpots.isEmpty() ? Optional.empty() : Optional.of(freeSpots.first());
    }
}
