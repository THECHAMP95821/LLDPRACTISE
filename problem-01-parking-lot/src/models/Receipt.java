package models;

import java.time.Instant;

public record Receipt(Vehicle vehicle,
                      int ticketId,
                      Spot spot,
                      Instant entryTime,
                      Instant exitTime,
                      long Amount) {
}
