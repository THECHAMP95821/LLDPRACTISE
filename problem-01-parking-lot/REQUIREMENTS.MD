# Problem 01: Multi-Floor Parking Lot System

## 1. Overview & Scope
Design and implement an in-memory, thread-safe **Multi-Floor Parking Lot System**. Multiple entry and exit gates operate concurrently to admit vehicles, issue parking tickets, calculate fees upon departure, and release spots back to the available pool.

### Out of Scope
- External payment gateway processing (checkout finalizes the exit and returns a receipt with the calculated fee).
- Advance spot reservations, EV charging stations, or cross-category spot upsizing.
- Database or file persistence (all state lives in memory).

---

## 2. Functional Requirements & Business Rules

1. **Building Layout & Vehicle-to-Spot Compatibility:**
    - The parking lot consists of multiple floors (`>= 1`), each configured with a fixed set of sequentially numbered spots (`>= 1`) categorized into three types: **Compact**, **Medium**, and **Large**.
    - Vehicles belong to one of three categories with strict 1:1 spot compatibility:
        - **Bike** -> Compact spot
        - **Car** -> Medium spot
        - **Truck** -> Large spot

2. **Extensible Spot Allocation:**
    - Spot assignment rules must be extensible so alternative allocation policies can be introduced without modifying core gate entry workflows.
    - **Default Policy (Nearest-First):** Assign the available compatible spot on the lowest floor first, breaking ties by the lowest spot number.
    - Reject entry if no compatible spot is currently available.

3. **Vehicle Entry:**
    - Admit a vehicle identified by its license plate and vehicle category, recording its entry timestamp (supporting both caller-supplied timestamps for deterministic testing and current system time).
    - Reject entry if a vehicle with the same license plate is already actively parked inside the lot.
    - Upon admission, mark the assigned spot as occupied and issue an active parking ticket containing a unique ticket ID, vehicle details, assigned floor and spot number, and entry time.

4. **Extensible Pricing & Vehicle Exit:**
    - Fee calculation rules must be extensible so alternative pricing models can be introduced without modifying core gate exit workflows.
    - **Default Policy (Hourly Ceiling Rate):** Charge an hourly rate differentiated by vehicle category (e.g., Bike: ₹20/hr, Car: ₹50/hr, Truck: ₹100/hr). Any partial hour rounds up to the next full hour, with a minimum charge of **1 hour** (including 0-second stays).
    - Process exit using a ticket ID and exit timestamp (supporting both caller-supplied timestamps and current system time).
    - Reject unknown ticket IDs or tickets that have already been closed.
    - Reject exit timestamps earlier than the ticket's entry timestamp without altering ticket or spot state.
    - Upon valid exit, close the ticket, release the spot back to the available pool, and return a receipt detailing the ticket ID, vehicle details, entry time, exit time, billed duration, and total fee.

5. **Availability Queries:**
    - Support querying the current count of available spots for a given vehicle or spot category.

---

## 3. Non-Functional Constraints
- **Concurrency:** Simultaneous entry and exit operations across multiple gates must be thread-safe—preventing double spot assignment, duplicate active vehicle admission, double spot release on concurrent duplicate exits, or internal state corruption.
