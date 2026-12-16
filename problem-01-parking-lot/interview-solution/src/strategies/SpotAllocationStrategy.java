package strategies;

import models.ParkingSpot;
import java.util.NavigableSet;
import java.util.Optional;

/** Called while the SpotManager lock is held: keep it fast and side-effect free. */
public interface SpotAllocationStrategy {
    Optional<ParkingSpot> select(NavigableSet<ParkingSpot> freeSpots);
}
