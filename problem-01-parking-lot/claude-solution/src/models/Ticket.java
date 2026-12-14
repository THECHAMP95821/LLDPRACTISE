package models;

import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Immutable facts + a single atomic lifecycle flag. {@link #close()} is a CAS, so exactly one of N
 * concurrent exit attempts wins - this is what prevents double spot release.
 */
public final class Ticket {
    private final String id;
    private final Vehicle vehicle;
    private final ParkingSpot spot;
    private final Instant entryTime;
    private final AtomicBoolean active = new AtomicBoolean(true);

    public Ticket(String id, Vehicle vehicle, ParkingSpot spot, Instant entryTime) {
        this.id = Objects.requireNonNull(id);
        this.vehicle = Objects.requireNonNull(vehicle);
        this.spot = Objects.requireNonNull(spot);
        this.entryTime = Objects.requireNonNull(entryTime);
    }

    public String id() { return id; }
    public Vehicle vehicle() { return vehicle; }
    public ParkingSpot spot() { return spot; }
    public Instant entryTime() { return entryTime; }
    public boolean isActive() { return active.get(); }

    /** @return true only for the single caller that transitions ACTIVE -> CLOSED. */
    public boolean close() { return active.compareAndSet(true, false); }

    @Override public String toString() {
        return "Ticket[" + id + ", " + vehicle.licensePlate() + ", floor " + spot.floor() + " spot " + spot.number() + "]";
    }
}
