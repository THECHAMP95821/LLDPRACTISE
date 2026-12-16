package repositories;

import models.Ticket;

import java.util.Optional;

public interface TicketRepository {
    /** Atomically claims the plate. @return false if it is already parked. */
    boolean reserveVehicle(String licensePlate);

    void releaseVehicle(String licensePlate);

    void save(Ticket ticket);

    Optional<Ticket> findById(long ticketId);
}
