package services;

import enums.SpotType;
import enums.VehicleType;
import models.Receipt;
import models.Spot;
import models.Ticket;
import models.Vehicle;
import repositories.SpotRepository;
import repositories.TicketRepository;
import strategies.IPricingStrategy;
import strategies.ISpotCompatibilityStrategy;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

public class ParkingLotService {
    private final SpotRepository spotRepository;
    private final TicketRepository ticketRepository;
    private final IPricingStrategy pricingStrategy;
    private final ISpotCompatibilityStrategy compatibilityStrategy;
    private final AtomicInteger ticketCounter = new AtomicInteger(0);

    public ParkingLotService(SpotRepository spotRepository,
                             TicketRepository ticketRepository,
                             IPricingStrategy pricingStrategy,
                             ISpotCompatibilityStrategy compatibilityStrategy) {
        this.spotRepository = spotRepository;
        this.ticketRepository = ticketRepository;
        this.pricingStrategy = pricingStrategy;
        this.compatibilityStrategy = compatibilityStrategy;
    }

    public Ticket park(String licensePlate, VehicleType vehicleType) {
        Objects.requireNonNull(vehicleType, "vehicleType must not be null");
        if (!ticketRepository.reserveVehicle(licensePlate)) {
            throw new IllegalStateException("Vehicle already parked: " + licensePlate);
        }

        Spot allocatedSpot = null;
        try {
            allocatedSpot = allocateCompatibleSpot(vehicleType)
                    .orElseThrow(() -> new IllegalStateException("No spots available for " + vehicleType));

            Ticket ticket = new Ticket(
                    new Vehicle(licensePlate, vehicleType),
                    Instant.now(),
                    allocatedSpot,
                    ticketCounter.incrementAndGet()
            );
            ticketRepository.saveTicket(ticket);
            return ticket;
        } catch (RuntimeException e) {
            if (allocatedSpot != null) {
                spotRepository.release(allocatedSpot);
            }
            ticketRepository.releaseVehicle(licensePlate);
            throw e;
        }
    }

    private Optional<Spot> allocateCompatibleSpot(VehicleType vehicleType) {
        for (SpotType spotType : compatibilityStrategy.compatibleSpotTypes(vehicleType)) {
            Optional<Spot> spot = spotRepository.allocateSpot(spotType);
            if (spot.isPresent()) {
                return spot;
            }
        }
        return Optional.empty();
    }

    public Receipt exit(int ticketId) {
        return exit(ticketId, Instant.now());
    }

    public Receipt exit(int ticketId, Instant exitTime) {
        Ticket ticket = ticketRepository.findByID(ticketId)
                .orElseThrow(() -> new IllegalArgumentException("Ticket not found: " + ticketId));

        Instant entryTime = ticket.getEntryTime();
        if (exitTime.isBefore(entryTime)) {
            throw new IllegalArgumentException("Exit time cannot be before entry time");
        }
        if (!ticket.close()) {
            throw new IllegalStateException("Ticket already closed: " + ticketId);
        }

        Vehicle vehicle = ticket.getVehicle();
        ticketRepository.releaseVehicle(vehicle.licensePlate());
        spotRepository.release(ticket.getSpot());

        Duration parked = Duration.between(entryTime, exitTime);
        long price = pricingStrategy.calculateFee(vehicle.vehicleType(), parked);
        return new Receipt(vehicle, ticketId, ticket.getSpot(), entryTime, exitTime, price);
    }

}
