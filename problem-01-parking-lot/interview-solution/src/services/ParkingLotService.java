package services;

import enums.SpotType;
import enums.VehicleType;
import exceptions.*;
import models.*;
import strategies.PricingStrategy;
import strategies.SpotAllocationStrategy;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class ParkingLotService {
    private final SpotManager spotManager;
    private final SpotAllocationStrategy allocation;
    private final PricingStrategy pricing;
    private final Map<String, Ticket> tickets = new ConcurrentHashMap<>();
    private final Set<String> activePlates = ConcurrentHashMap.newKeySet();
    private final AtomicLong ticketCounter = new AtomicLong();

    public ParkingLotService(SpotManager spotManager, SpotAllocationStrategy allocation, PricingStrategy pricing) {
        this.spotManager = spotManager;
        this.allocation = allocation;
        this.pricing = pricing;
    }

    public Ticket enter(String plate, VehicleType type) { return enter(plate, type, Instant.now()); }

    public Ticket enter(String plate, VehicleType type, Instant entryTime) {
        if (plate == null || plate.isBlank() || type == null || entryTime == null)
            throw new IllegalArgumentException("plate, type and entry time are required");
        String normalized = plate.trim().toUpperCase();

        // RACE 1: duplicate plate. Set.add is atomic -> exactly one concurrent caller wins.
        if (!activePlates.add(normalized))
            throw new DuplicateVehicleException("Already parked: " + normalized);

        ParkingSpot spot = spotManager.acquire(type.spotType(), allocation).orElse(null);
        if (spot == null) {
            activePlates.remove(normalized);          // roll back the claim
            throw new NoSpotAvailableException("No " + type.spotType() + " spot free");
        }
        Ticket ticket = new Ticket("T-" + ticketCounter.incrementAndGet(), normalized, type, spot, entryTime);
        tickets.put(ticket.getId(), ticket);
        return ticket;
    }

    public Receipt exit(String ticketId) { return exit(ticketId, Instant.now()); }

    public Receipt exit(String ticketId, Instant exitTime) {
        Ticket ticket = ticketId == null ? null : tickets.get(ticketId);
        if (ticket == null) throw new InvalidTicketException("Unknown ticket: " + ticketId);
        if (!ticket.isActive()) throw new InvalidTicketException("Ticket already closed: " + ticketId);
        if (exitTime.isBefore(ticket.getEntryTime())) throw new InvalidTicketException("Exit before entry");

        PricingStrategy.Fee fee = pricing.calculate(ticket.getVehicleType(), ticket.getEntryTime(), exitTime);

        // RACE 3: duplicate exit. CAS lets one caller through; only that one releases the spot.
        if (!ticket.close()) throw new InvalidTicketException("Ticket already closed: " + ticketId);
        spotManager.release(ticket.getSpot());
        activePlates.remove(ticket.getPlate());

        return new Receipt(ticket.getId(), ticket.getPlate(), ticket.getVehicleType(),
                ticket.getEntryTime(), exitTime, fee.billedHours(), fee.amountPaise());
    }

    public int availableSpots(SpotType type) { return spotManager.available(type); }
}
