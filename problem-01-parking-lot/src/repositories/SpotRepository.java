package repositories;

import enums.SpotType;
import models.Floor;
import models.Spot;
import strategies.ISpotAllocationStrategy;

import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

public class SpotRepository {

    private static final class Pool{
        final ReentrantLock lock = new ReentrantLock();
        final TreeSet<Spot> available = new TreeSet<>();
        final HashSet<Spot> occupied = new HashSet<>();
    }

    private final Map<SpotType, Pool> pools = new EnumMap<>(SpotType.class);
    private final ISpotAllocationStrategy strategy;

    public SpotRepository(List<Floor>floors, ISpotAllocationStrategy strategy){
        this.strategy = strategy;
        for(SpotType t: SpotType.values()){
            pools.put(t, new Pool());
        }
        for(Floor f: floors){
            int number = 1;
            for(SpotType t: SpotType.values()){
                int cnt = f.countOf(t);
                Pool p = pools.get(t);
                for(int i=1;i<=cnt;i++){
                    Spot spot = new Spot(f.floor(), number++, t);
                    p.available.add(spot);
                }
            }
        }
    }

    public Optional<Spot> allocateSpot(SpotType type){
        Pool p = pools.get(type);
        p.lock.lock();
        try{
            Optional<Spot> chosen = strategy.chooseSpot(p.available);
            chosen.ifPresent((spot)->{
                p.available.remove(spot);
                p.occupied.add(spot);
            });
            return chosen;
        }
        finally{
            p.lock.unlock();
        }
    }

    public void release(Spot spot){
        Pool p = pools.get(spot.spotType());
        p.lock.lock();
        try{
            if(!p.occupied.remove(spot)) return;
            p.available.add(spot);
        }
        finally{
            p.lock.unlock();
        }
    }



}
