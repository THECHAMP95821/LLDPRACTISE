package strategies;

import models.ParkingSpot;
import java.util.NavigableSet;
import java.util.Optional;

/** Lowest floor, then lowest spot number. O(1) because the free set is kept sorted. */
public class NearestFirstAllocationStrategy implements SpotAllocationStrategy {
    @Override public Optional<ParkingSpot> select(NavigableSet<ParkingSpot> freeSpots) {
        return freeSpots.isEmpty() ? Optional.empty() : Optional.of(freeSpots.first());
    }
}
