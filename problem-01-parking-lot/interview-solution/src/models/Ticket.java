package models;

import enums.VehicleType;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;

public class Ticket {
    private final String id;
    private final String plate;
    private final VehicleType vehicleType;
    private final ParkingSpot spot;
    private final Instant entryTime;
    private final AtomicBoolean active = new AtomicBoolean(true);

    public Ticket(String id, String plate, VehicleType vehicleType, ParkingSpot spot, Instant entryTime) {
        this.id = id;
        this.plate = plate;
        this.vehicleType = vehicleType;
        this.spot = spot;
        this.entryTime = entryTime;
    }

    public String getId() { return id; }
    public String getPlate() { return plate; }
    public VehicleType getVehicleType() { return vehicleType; }
    public ParkingSpot getSpot() { return spot; }
    public Instant getEntryTime() { return entryTime; }
    public boolean isActive() { return active.get(); }

    /** Compare-and-set: true for exactly one caller, however many race. */
    public boolean close() { return active.compareAndSet(true, false); }
}
