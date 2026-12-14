package models;

import java.time.Duration;
import java.time.Instant;

public record Receipt(String ticketId, Vehicle vehicle, ParkingSpot spot, Instant entryTime,
                      Instant exitTime, Duration billedDuration, long totalFeePaise) {
    public String formattedFee() { return String.format("Rs %d.%02d", totalFeePaise / 100, totalFeePaise % 100); }
}
