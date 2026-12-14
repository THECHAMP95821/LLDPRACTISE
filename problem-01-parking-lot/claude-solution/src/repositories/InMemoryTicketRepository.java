package repositories;

import models.Ticket;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Closed tickets are retained so "already closed" can be told apart from "unknown". Evict/archive in production. */
public class InMemoryTicketRepository implements TicketRepository {
    private final ConcurrentHashMap<String, Ticket> tickets = new ConcurrentHashMap<>();

    @Override public void save(Ticket ticket) { tickets.put(ticket.id(), ticket); }
    @Override public Optional<Ticket> findById(String id) { return Optional.ofNullable(id).map(tickets::get); }
}
