package repositories;

import enums.SpotType;
import models.ParkingSpot;
import strategies.SpotAllocationStrategy;
import java.util.Optional;

public interface SpotRepository {
    /** Atomically selects (via strategy) and marks a free spot of the type as occupied. */
    Optional<ParkingSpot> acquire(SpotType type, SpotAllocationStrategy strategy);

    /** Returns a spot to the pool. Throws IllegalStateException on double release. */
    void release(ParkingSpot spot);

    int availableCount(SpotType type);

    int totalCount(SpotType type);
}
