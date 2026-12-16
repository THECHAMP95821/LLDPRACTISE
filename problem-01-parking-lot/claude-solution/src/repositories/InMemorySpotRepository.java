package repositories;

import enums.SpotType;
import exceptions.SpotNotFoundException;
import models.FloorLayout;
import models.ParkingSpot;
import strategies.SpotAllocationStrategy;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Lock striping by SpotType: bikes, cars and trucks never contend with each other.
 * Every spot lives in exactly one pool, and a pool's state is only touched under its lock,
 * so there is no cross-lock ordering and no deadlock possibility.
 */
public class InMemorySpotRepository implements SpotRepository {

    private static final class Pool {
        final ReentrantLock lock = new ReentrantLock();
        final TreeSet<ParkingSpot> available = new TreeSet<>();
        final Set<ParkingSpot> occupied = new HashSet<>();
        final Set<ParkingSpot> outOfService = new HashSet<>();
        /** Occupied spots flagged out-of-service: diverted on release instead of freed. */
        final Set<ParkingSpot> pendingOutOfService = new HashSet<>();
    }

    private final Map<SpotType, Pool> pools = new EnumMap<>(SpotType.class);
    private final Map<String, ParkingSpot> catalog = new HashMap<>(); // immutable after construction

    public InMemorySpotRepository(List<FloorLayout> layouts) {
        for (SpotType t : SpotType.values()) {
            pools.put(t, new Pool());
        }
        Set<Integer> seenFloors = new HashSet<>();
        for (FloorLayout layout : layouts) {
            if (!seenFloors.add(layout.floor())) {
                throw new IllegalArgumentException("Duplicate floor " + layout.floor());
            }
            int number = 1; // numbered uniquely per floor across all sizes
            for (SpotType type : SpotType.values()) {
                for (int i = 0; i < layout.countOf(type); i++) {
                    ParkingSpot spot = new ParkingSpot(layout.floor(), number++, type);
                    pools.get(type).available.add(spot);
                    catalog.put(key(spot.floor(), spot.number()), spot);
                }
            }
        }
    }

    @Override
    public Optional<ParkingSpot> allocate(SpotType type, SpotAllocationStrategy strategy) {
        Pool pool = pools.get(type);
        pool.lock.lock();
        try {
            Optional<ParkingSpot> chosen = strategy.choose(pool.available);
            chosen.ifPresent(spot -> {
                pool.available.remove(spot);
                pool.occupied.add(spot);
            });
            return chosen;
        } finally {
            pool.lock.unlock();
        }
    }

    @Override
    public void release(ParkingSpot spot) {
        Pool pool = pools.get(spot.type());
        pool.lock.lock();
        try {
            if (!pool.occupied.remove(spot)) {
                return;
            }
            if (pool.pendingOutOfService.remove(spot)) {
                pool.outOfService.add(spot);
            } else {
                pool.available.add(spot);
            }
        } finally {
            pool.lock.unlock();
        }
    }

    @Override
    public int availableCount(int floor, SpotType type) {
        Pool pool = pools.get(type);
        pool.lock.lock();
        try {
            int count = 0;
            for (ParkingSpot s : pool.available) {
                if (s.floor() == floor) {
                    count++;
                }
            }
            return count;
        } finally {
            pool.lock.unlock();
        }
    }

    @Override
    public void markOutOfService(ParkingSpot spot) {
        requireKnown(spot);
        Pool pool = pools.get(spot.type());
        pool.lock.lock();
        try {
            if (pool.available.remove(spot)) {
                pool.outOfService.add(spot);
            } else if (pool.occupied.contains(spot)) {
                pool.pendingOutOfService.add(spot);
            }
        } finally {
            pool.lock.unlock();
        }
    }

    @Override
    public void restoreService(ParkingSpot spot) {
        requireKnown(spot);
        Pool pool = pools.get(spot.type());
        pool.lock.lock();
        try {
            pool.pendingOutOfService.remove(spot);
            if (pool.outOfService.remove(spot)) {
                pool.available.add(spot);
            }
        } finally {
            pool.lock.unlock();
        }
    }

    @Override
    public Optional<ParkingSpot> find(int floor, int number) {
        return Optional.ofNullable(catalog.get(key(floor, number)));
    }

    private void requireKnown(ParkingSpot spot) {
        if (!spot.equals(catalog.get(key(spot.floor(), spot.number())))) {
            throw new SpotNotFoundException("Unknown spot " + spot);
        }
    }

    private static String key(int floor, int number) {
        return floor + ":" + number;
    }
}
