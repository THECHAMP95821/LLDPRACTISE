package models;

import java.time.Duration;
import java.time.Instant;

/** feeMinor is in minor currency units (paise/cents) - never floating point. */
public record Receipt(long ticketId, Vehicle vehicle, ParkingSpot spot,
                      Instant entryTime, Instant exitTime, Duration duration, long feeMinor) {
}
