package models;

import enums.VehicleType;
import java.time.Instant;

public record Receipt(String ticketId, String plate, VehicleType vehicleType, Instant entryTime,
                      Instant exitTime, long billedHours, long feePaise) { }
