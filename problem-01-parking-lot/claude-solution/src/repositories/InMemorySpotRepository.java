package repositories;

import enums.SpotType;
import models.FloorLayout;
import models.ParkingSpot;
import strategies.SpotAllocationStrategy;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableSet;
import java.util.Optional;
import java.util.TreeSet;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Lock striping by SpotType: bikes, cars and trucks never contend with each other, and because an
 * operation only ever touches ONE type, no operation holds two locks - deadlock is impossible by
 * construction. Select+remove happens inside one critical section, so double assignment cannot occur.
 */
public class InMemorySpotRepository implements SpotRepository {

    private static final class Pool {
        final ReentrantLock lock = new ReentrantLock();
        final TreeSet<ParkingSpot> free = new TreeSet<>();
        final NavigableSet<ParkingSpot> freeView = Collections.unmodifiableNavigableSet(free);
        int total;
    }

    private final Map<SpotType, Pool> pools = new EnumMap<>(SpotType.class); // built once, read-only afterwards

    public InMemorySpotRepository(List<FloorLayout> floors) {
        if (floors == null || floors.isEmpty()) throw new IllegalArgumentException("at least one floor required");
        for (SpotType t : SpotType.values()) pools.put(t, new Pool());
        int floorNo = 1;
        for (FloorLayout f : floors) {
            int n = 1;
            n = add(floorNo, n, f.compact(), SpotType.COMPACT);
            n = add(floorNo, n, f.medium(), SpotType.MEDIUM);
            add(floorNo, n, f.large(), SpotType.LARGE);
            floorNo++;
        }
    }

    private int add(int floor, int start, int count, SpotType type) {
        Pool p = pools.get(type);
        for (int i = 0; i < count; i++) p.free.add(new ParkingSpot(floor, start + i, type));
        p.total += count;
        return start + count;
    }

    @Override public Optional<ParkingSpot> acquire(SpotType type, SpotAllocationStrategy strategy) {
        Pool p = pools.get(type);
        p.lock.lock();
        try {
            Optional<ParkingSpot> chosen = strategy.select(p.freeView);
            chosen.ifPresent(s -> {
                if (!p.free.remove(s)) throw new IllegalStateException("strategy returned a non-free spot: " + s);
            });
            return chosen;
        } finally {
            p.lock.unlock();
        }
    }

    @Override public void release(ParkingSpot spot) {
        Pool p = pools.get(spot.type());
        p.lock.lock();
        try {
            if (!p.free.add(spot)) throw new IllegalStateException("double release of " + spot);
        } finally {
            p.lock.unlock();
        }
    }

    @Override public int availableCount(SpotType type) {
        Pool p = pools.get(type);
        p.lock.lock();
        try { return p.free.size(); } finally { p.lock.unlock(); }
    }

    @Override public int totalCount(SpotType type) { return pools.get(type).total; } // immutable after construction
}
