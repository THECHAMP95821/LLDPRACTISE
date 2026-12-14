package strategies;

import models.ParkingSpot;
import java.util.NavigableSet;
import java.util.Optional;

/**
 * Picks one spot from the currently free spots of a single type. Called while the repository holds
 * that type's lock, so implementations must be fast, side-effect free and must not call back into it.
 * The set is a read-only view sorted nearest-first.
 */
public interface SpotAllocationStrategy {
    Optional<ParkingSpot> select(NavigableSet<ParkingSpot> freeSpots);
}
