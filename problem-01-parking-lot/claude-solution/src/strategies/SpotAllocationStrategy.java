package strategies;

import models.ParkingSpot;

import java.util.Optional;
import java.util.SortedSet;

/** Pure selection over a snapshot of free spots. Invoked under the pool lock - must not block. */
public interface SpotAllocationStrategy {
    Optional<ParkingSpot> choose(SortedSet<ParkingSpot> available);
}
