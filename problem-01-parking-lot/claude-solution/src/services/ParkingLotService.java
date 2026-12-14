package services;

import enums.SpotType;
import enums.VehicleType;
import exceptions.*;
import models.*;
import repositories.SpotRepository;
import repositories.TicketRepository;
import strategies.PricingStrategy;
import strategies.SpotAllocationStrategy;
import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Orchestrates entry/exit. Holds no coarse lock: correctness comes from three atomic primitives -
 * (1) Set.add on the active-plate set (duplicate admission), (2) repository's per-type critical section
 * (double assignment), (3) Ticket.close() CAS (double exit / double release).
 */
public class ParkingLotService {
    private final SpotRepository spots;
    private final TicketRepository tickets;
    private final SpotAllocationStrategy allocation;
    private final PricingStrategy pricing;
    private final Set<String> activePlates = ConcurrentHashMap.newKeySet();
    private final AtomicLong ticketSeq = new AtomicLong();

    public ParkingLotService(SpotRepository spots, TicketRepository tickets, SpotAllocationStrategy allocation,
                             PricingStrategy pricing) {
        this.spots = Objects.requireNonNull(spots);
        this.tickets = Objects.requireNonNull(tickets);
        this.allocation = Objects.requireNonNull(allocation);
        this.pricing = Objects.requireNonNull(pricing);
    }

    public Ticket enter(String licensePlate, VehicleType type) { return enter(licensePlate, type, Instant.now()); }

    public Ticket enter(String licensePlate, VehicleType type, Instant entryTime) {
        Vehicle vehicle = new Vehicle(licensePlate, type);   // validates + normalises
        Objects.requireNonNull(entryTime, "entry time");

        // Atomic claim: of N concurrent entries with the same plate exactly one proceeds.
        if (!activePlates.add(vehicle.licensePlate()))
            throw new DuplicateVehicleException("Vehicle already parked: " + vehicle.licensePlate());

        ParkingSpot spot = null;
        try {
            spot = spots.acquire(type.requiredSpotType(), allocation)
                    .orElseThrow(() -> new NoSpotAvailableException("No " + type.requiredSpotType() + " spot available"));
            Ticket ticket = new Ticket("T-" + ticketSeq.incrementAndGet(), vehicle, spot, entryTime);
            tickets.save(ticket);
            return ticket;
        } catch (RuntimeException e) {               // roll back so a failed entry leaves no trace
            if (spot != null) spots.release(spot);
            activePlates.remove(vehicle.licensePlate());
            throw e;
        }
    }

    public Receipt exit(String ticketId) { return exit(ticketId, Instant.now()); }

    public Receipt exit(String ticketId, Instant exitTime) {
        Objects.requireNonNull(exitTime, "exit time");
        Ticket ticket = tickets.findById(ticketId)
                .orElseThrow(() -> new TicketNotFoundException("Unknown ticket: " + ticketId));
        if (!ticket.isActive()) throw new TicketAlreadyClosedException("Ticket already closed: " + ticketId);
        if (exitTime.isBefore(ticket.entryTime()))
            throw new InvalidExitTimeException("Exit " + exitTime + " is before entry " + ticket.entryTime());

        // Everything that can fail runs BEFORE the state transition, so a rejected exit changes nothing.
        FeeQuote quote = pricing.quote(ticket.vehicle().type(), ticket.entryTime(), exitTime);

        if (!ticket.close())                          // CAS: single winner among concurrent duplicate exits
            throw new TicketAlreadyClosedException("Ticket already closed: " + ticketId);
        spots.release(ticket.spot());
        activePlates.remove(ticket.vehicle().licensePlate());

        return new Receipt(ticket.id(), ticket.vehicle(), ticket.spot(), ticket.entryTime(), exitTime,
                quote.billedDuration(), quote.amountPaise());
    }

    public int availableSpots(SpotType type) { return spots.availableCount(type); }

    public int availableSpotsFor(VehicleType type) { return spots.availableCount(type.requiredSpotType()); }
}
