package services;

import enums.SpotType;
import enums.VehicleType;
import exceptions.DuplicateVehicleException;
import exceptions.InvalidExitTimeException;
import exceptions.NoSpotAvailableException;
import exceptions.TicketAlreadyClosedException;
import exceptions.TicketNotFoundException;
import models.ParkingSpot;
import models.Receipt;
import models.Ticket;
import models.Vehicle;
import repositories.SpotRepository;
import repositories.TicketRepository;
import strategies.PricingStrategy;
import strategies.SpotAllocationStrategy;
import strategies.SpotCompatibilityPolicy;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Orchestrates entry/exit. Holds no locks itself; atomicity comes from:
 *  - plate reservation (atomic set add)      -> one active ticket per vehicle
 *  - per-type pool lock in SpotRepository    -> one vehicle per spot
 *  - Ticket.close() CAS                      -> one exit per ticket
 */
public class ParkingLotService {
    private final SpotRepository spotRepository;
    private final TicketRepository ticketRepository;
    private final SpotAllocationStrategy allocationStrategy;
    private final SpotCompatibilityPolicy compatibilityPolicy;
    private final PricingStrategy pricingStrategy;
    private final AtomicLong ticketSequence = new AtomicLong();

    public ParkingLotService(SpotRepository spotRepository, TicketRepository ticketRepository,
                             SpotAllocationStrategy allocationStrategy,
                             SpotCompatibilityPolicy compatibilityPolicy,
                             PricingStrategy pricingStrategy) {
        this.spotRepository = spotRepository;
        this.ticketRepository = ticketRepository;
        this.allocationStrategy = allocationStrategy;
        this.compatibilityPolicy = compatibilityPolicy;
        this.pricingStrategy = pricingStrategy;
    }

    public Ticket park(String licensePlate, VehicleType type) {
        return park(licensePlate, type, Instant.now());
    }

    public Ticket park(String licensePlate, VehicleType type, Instant entryTime) {
        Vehicle vehicle = new Vehicle(licensePlate, type);
        if (!ticketRepository.reserveVehicle(vehicle.licensePlate())) {
            throw new DuplicateVehicleException("Vehicle already parked: " + vehicle.licensePlate());
        }
        boolean success = false;
        ParkingSpot spot = null;
        try {
            spot = allocateSpot(type);
            Ticket ticket = new Ticket(ticketSequence.incrementAndGet(), vehicle, spot, entryTime);
            ticketRepository.save(ticket);
            success = true;
            return ticket;
        } finally {
            if (!success) { // roll back so a failed entry leaks neither the plate nor the spot
                if (spot != null) {
                    spotRepository.release(spot);
                }
                ticketRepository.releaseVehicle(vehicle.licensePlate());
            }
        }
    }

    public Receipt exit(long ticketId, Instant exitTime) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new TicketNotFoundException("Unknown ticket " + ticketId));
        if (!ticket.isActive()) {
            throw new TicketAlreadyClosedException("Ticket already closed: " + ticketId);
        }
        if (exitTime.isBefore(ticket.entryTime())) {
            throw new InvalidExitTimeException("Exit " + exitTime + " is before entry " + ticket.entryTime());
        }
        if (!ticket.close()) { // lost the race against a concurrent exit
            throw new TicketAlreadyClosedException("Ticket already closed: " + ticketId);
        }
        spotRepository.release(ticket.spot());
        ticketRepository.releaseVehicle(ticket.vehicle().licensePlate());

        Duration duration = Duration.between(ticket.entryTime(), exitTime);
        long fee = pricingStrategy.calculateFee(ticket.vehicle().type(), duration);
        return new Receipt(ticket.id(), ticket.vehicle(), ticket.spot(),
                ticket.entryTime(), exitTime, duration, fee);
    }

    public int availableSpots(int floor, SpotType type) {
        return spotRepository.availableCount(floor, type);
    }

    public void markOutOfService(int floor, int number) {
        spotRepository.markOutOfService(requireSpot(floor, number));
    }

    public void restoreService(int floor, int number) {
        spotRepository.restoreService(requireSpot(floor, number));
    }

    private ParkingSpot requireSpot(int floor, int number) {
        return spotRepository.find(floor, number)
                .orElseThrow(() -> new exceptions.SpotNotFoundException("No spot " + floor + "/" + number));
    }

    private ParkingSpot allocateSpot(VehicleType type) {
        for (SpotType spotType : compatibilityPolicy.compatibleSpotTypes(type)) {
            Optional<ParkingSpot> spot = spotRepository.allocate(spotType, allocationStrategy);
            if (spot.isPresent()) {
                return spot.orElseThrow();
            }
        }
        throw new NoSpotAvailableException("No compatible spot available for " + type);
    }
}
