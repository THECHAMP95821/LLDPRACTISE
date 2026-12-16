package repositories;

import enums.SpotType;
import models.ParkingSpot;
import strategies.SpotAllocationStrategy;

import java.util.Optional;

public interface SpotRepository {
    /** Atomically picks (via strategy) and occupies a free spot of the given type. */
    Optional<ParkingSpot> allocate(SpotType type, SpotAllocationStrategy strategy);

    /** Idempotent: releasing a spot that is not occupied is a no-op. */
    void release(ParkingSpot spot);

    int availableCount(int floor, SpotType type);

    void markOutOfService(ParkingSpot spot);

    void restoreService(ParkingSpot spot);

    Optional<ParkingSpot> find(int floor, int number);
}
