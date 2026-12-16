# Problem 02: Vending Machine System

## 1. Overview & Scope
Design and implement an in-memory, thread-safe **Vending Machine System**. Customers select products, insert physical currency denominations, and receive dispensed items along with exact change—or cancel mid-transaction for a full refund. Operators manage product inventory and internal cash reserves while the machine is idle.

### Out of Scope
- Digital payments (UPI, cards, wallets) — scoped strictly to discrete physical currency denominations so change dispensing logic is exercised.
- Multi-item shopping carts (each transaction purchases a specified quantity of one selected product).
- Hardware motor drivers, temperature sensors, or persistent storage.

---

## 2. Functional Requirements & Business Rules

1. **Product Catalog & Inventory:**
    - The machine maintains a catalog of products, each identified by a unique product ID, name, unit price (in whole currency units, e.g., rupees), and current available stock quantity (`>= 0`).
    - Support querying the current catalog and available stock quantities.

2. **Supported Currency & Cash Reserve:**
    - The machine accepts a fixed set of valid physical currency denominations (e.g., `1`, `2`, `5`, `10`, `20`, `50`, `100`) and maintains an internal count of available coins/notes per denomination for making change.
    - Reject any invalid or unsupported denomination immediately without altering session state.

3. **Customer Transaction Lifecycle (State-Driven Flow):**
    - **Step 1 — Product Selection:**
        - While idle, a customer selects a `productId` and desired `quantity` (`>= 1`).
        - Reject unknown product IDs, non-positive quantities, or requests exceeding available stock without starting an active transaction.
        - Reject selection if another customer transaction is already in progress.
    - **Step 2 — Currency Insertion:**
        - Once a product and quantity are selected, the customer inserts valid currency denominations one at a time, accumulating an active session balance.
        - Reject currency insertion if no product has been selected yet.
    - **Step 3 — Dispense & Change Calculation:**
        - When the accumulated balance reaches or exceeds `unitPrice * quantity`, the machine dispenses the requested product quantity and returns the exact `balance - totalCost` change using available denominations in the machine's cash reserve (combining the machine's existing reserve with the denominations inserted during the current session).
        - **Insufficient Change Rollback:** If exact change cannot be assembled from the available denominations, the machine must abort the purchase, keep product stock unchanged, refund the exact denominations inserted by the customer during the session, and return to the idle state.
        - Upon successful dispense, deduct the purchased quantity from product stock, update internal denomination counts accurately, return a transaction result containing the dispensed items and change breakdown, and reset to idle.
    - **Cancellation:**
        - At any point before dispensing completes, the customer may cancel the active transaction.
        - Cancellation returns the exact denominations inserted so far (if any), leaves product stock untouched, and resets the machine to the idle state.
        - Reject cancellation when the machine is already idle.

4. **Operator Maintenance Operations:**
    - Support restocking product quantities, adding new products, and replenishing or collecting cash denominations from the internal cash reserve.
    - Reject all operator maintenance operations if a customer transaction is currently active.

---

## 3. Non-Functional Constraints
- **Concurrency:** Concurrent customer actions and operator maintenance calls must be thread-safe—preventing interleaved customer sessions, negative product stock, negative denomination counts, or corrupted state transitions.