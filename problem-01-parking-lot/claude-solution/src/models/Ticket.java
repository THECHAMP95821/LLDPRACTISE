package models;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;

/** Identity fields are immutable; the only mutable state is the active flag, flipped once via CAS. */
public final class Ticket {
    private final long id;
    private final Vehicle vehicle;
    private final ParkingSpot spot;
    private final Instant entryTime;
    private final AtomicBoolean active = new AtomicBoolean(true);

    public Ticket(long id, Vehicle vehicle, ParkingSpot spot, Instant entryTime) {
        this.id = id;
        this.vehicle = vehicle;
        this.spot = spot;
        this.entryTime = entryTime;
    }

    public long id() { return id; }
    public Vehicle vehicle() { return vehicle; }
    public ParkingSpot spot() { return spot; }
    public Instant entryTime() { return entryTime; }
    public boolean isActive() { return active.get(); }

    /** @return true for exactly one caller, no matter how many race to close. */
    public boolean close() {
        return active.compareAndSet(true, false);
    }
}
