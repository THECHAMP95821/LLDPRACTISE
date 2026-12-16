package repositories;

import models.Ticket;

import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class TicketRepository {
    private final ConcurrentHashMap<Integer, Ticket> tickets = new ConcurrentHashMap<>();
    private final Set<String> parkedPlates = ConcurrentHashMap.newKeySet();

    public void saveTicket(Ticket ticket){
        tickets.put(ticket.getId(), ticket);
    }

    public Optional<Ticket> findByID(int ticketId){
        return Optional.ofNullable(tickets.get(ticketId));
    }

    public boolean reserveVehicle(String licensePlate){
        return parkedPlates.add(licensePlate);
    }

    public boolean releaseVehicle(String licensePlate){
        return parkedPlates.remove(licensePlate);
    }

}
