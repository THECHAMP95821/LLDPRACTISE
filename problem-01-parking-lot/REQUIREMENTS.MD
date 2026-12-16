# Problem 1: Multi-Floor Parking Lot System

## Overview
Build an in-memory Multi-Floor Parking Lot System capable of handling concurrent vehicle entries and exits across multiple floors.

---

## Functional Requirements

### 1. Lot Configuration & Availability
- The parking lot consists of multiple numbered floors, each configured with a set of parking spots of different sizes (Small, Medium, Large).
- A parking spot can be available, occupied, or out of service.
- The system must allow querying real-time available spot counts per floor and spot size.

### 2. Vehicle & Spot Compatibility
- Supported vehicle types: Bike, Car, Truck.
- Default mapping:
   - Bike -> Small spot
   - Car -> Medium spot
   - Truck -> Large spot
- Compatibility rules should be designed so they can be changed or extended later without rewriting core parking logic.

### 3. Vehicle Entry
- When a vehicle arrives with its license plate and vehicle type:
   - Reject the request if the same vehicle is already parked inside the lot with an active ticket.
   - Find an available compatible spot using a pluggable spot allocation rule (default: lowest floor first, then lowest spot number).
   - Mark the spot as occupied, record the entry timestamp, and issue an active parking ticket identifying the vehicle, assigned floor/spot, and entry time.
   - If no compatible spot is available on any floor, reject the request cleanly.

### 4. Vehicle Exit & Fee Calculation
- When a vehicle exits by presenting its ticket along with an exit timestamp:
   - Validate that the ticket exists, is currently active, and the exit timestamp is not earlier than the entry timestamp. Reject invalid or already-closed tickets.
   - Calculate the parking fee using a pluggable pricing rule:
      - Default rule (Hourly Ceiling): Minimum 1 hour charged; any partial hour rounds up to the next full hour. Hourly rates differ by vehicle type (e.g., Bike: 20/hr, Car: 50/hr, Truck: 100/hr).
   - Close the ticket, free the parking spot so it becomes available again, and return a payment receipt containing the ticket reference, vehicle details, entry/exit timestamps, total duration, and final fee.

---

## Non-Functional & Edge-Case Requirements
- **Concurrency Safety:** Multiple threads entering and exiting simultaneously must never:
   - Assign the same spot to two vehicles.
   - Allow the same vehicle to obtain two concurrent active tickets.
   - Process an exit twice for the same ticket or corrupt available spot counts.
- **Granularity:** Avoid locking the entire parking lot with a single coarse global lock for all operations.
- **Accuracy:** Handle monetary calculations without floating-point precision loss.

---

## Scenarios to Verify in `Main.java`
1. **Standard Flow:** Park Bikes, Cars, and Trucks across multiple floors; verify lowest-floor-first allocation, partial-hour and minimum 1-hour fee calculations, spot release upon exit, and reuse of freed spots.
2. **Negative Cases:**
   - Attempting to park when all spots for that vehicle type are full.
   - Attempting to park a vehicle that already has an active ticket.
   - Attempting to exit with an unknown ticket, an already-closed ticket, or an exit time earlier than entry time.
3. **Concurrency Stress Test:**
   - Launch 50+ concurrent threads trying to park Cars when only 10 Medium spots exist: verify exactly 10 succeed, the rest fail cleanly, no spot is double-assigned, and available Medium spots drop to 0.
   - Concurrently exit those 10 cars while also firing duplicate exit attempts for the same tickets: verify exactly 10 receipts are issued and all 10 spots become available again.