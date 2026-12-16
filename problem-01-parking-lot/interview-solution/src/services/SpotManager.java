package services;

import enums.SpotType;
import models.FloorLayout;
import models.ParkingSpot;
import strategies.SpotAllocationStrategy;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;

/**
 * Owns spot availability. One coarse lock (synchronized): correct and simple.
 * Upgrade path: one lock per SpotType, safe because an operation touches only one type.
 */
public class SpotManager {
    private final Map<SpotType, TreeSet<ParkingSpot>> freeSpots = new EnumMap<>(SpotType.class);

    public SpotManager(List<FloorLayout> floors) {
        if (floors == null || floors.isEmpty()) throw new IllegalArgumentException("need at least one floor");
        for (SpotType t : SpotType.values()) freeSpots.put(t, new TreeSet<>());
        int floor = 1;
        for (FloorLayout f : floors) {
            int number = 1;
            number = add(floor, number, f.compact(), SpotType.COMPACT);
            number = add(floor, number, f.medium(), SpotType.MEDIUM);
            add(floor, number, f.large(), SpotType.LARGE);
            floor++;
        }
    }

    private int add(int floor, int start, int count, SpotType type) {
        for (int i = 0; i < count; i++) freeSpots.get(type).add(new ParkingSpot(floor, start + i, type));
        return start + count;
    }

    /** Select + remove in one critical section: two gates can never get the same spot. */
    public synchronized Optional<ParkingSpot> acquire(SpotType type, SpotAllocationStrategy strategy) {
        TreeSet<ParkingSpot> free = freeSpots.get(type);
        Optional<ParkingSpot> chosen = strategy.select(Collections.unmodifiableNavigableSet(free));
        chosen.ifPresent(free::remove);
        return chosen;
    }

    public synchronized void release(ParkingSpot spot) {
        if (!freeSpots.get(spot.type()).add(spot)) throw new IllegalStateException("double release " + spot);
    }

    public synchronized int available(SpotType type) { return freeSpots.get(type).size(); }
}
