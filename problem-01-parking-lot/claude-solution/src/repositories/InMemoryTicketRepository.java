package repositories;

import models.Ticket;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryTicketRepository implements TicketRepository {
    private final Map<Long, Ticket> tickets = new ConcurrentHashMap<>();
    private final Set<String> parkedPlates = ConcurrentHashMap.newKeySet();

    @Override
    public boolean reserveVehicle(String licensePlate) {
        return parkedPlates.add(licensePlate);
    }

    @Override
    public void releaseVehicle(String licensePlate) {
        parkedPlates.remove(licensePlate);
    }

    @Override
    public void save(Ticket ticket) {
        tickets.put(ticket.id(), ticket);
    }

    @Override
    public Optional<Ticket> findById(long ticketId) {
        return Optional.ofNullable(tickets.get(ticketId));
    }
}
