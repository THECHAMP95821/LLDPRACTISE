package models;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;

public class Ticket {
    private final Vehicle vehicle;
    private final Instant entryTime;
    private final Spot spot;
    private final int id;
    private final AtomicBoolean isActive = new AtomicBoolean(true);

    public Ticket(Vehicle vehicle, Instant entryTime, Spot spot, int id) {
        this.vehicle = vehicle;
        this.entryTime = entryTime;
        this.spot = spot;
        this.id = id;
    }

    public boolean isActive() {
        return isActive.get();
    }

    public boolean close(){
        return isActive.compareAndSet(true,false);
    }

    public int getId() {
        return id;
    }

    public Spot getSpot() {
        return spot;
    }

    public Instant getEntryTime() {
        return entryTime;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }
}
