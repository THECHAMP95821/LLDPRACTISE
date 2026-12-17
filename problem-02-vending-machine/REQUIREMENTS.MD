# Problem 2: Vending Machine System

## Overview
Design and implement an in-memory **Vending Machine** capable of selling products across numbered slots, accepting cash in specific denominations, dispensing exact change from its cash box, handling cancellations with full refunds, and supporting admin restocking and cash management.

---

## Functional Requirements

### 1. Product Catalog & Inventory
- The machine stores products across distinct slots/codes, where each slot holds a product (name, unit price) and an available quantity.
- Users can browse all available slots along with their prices and remaining stock.
- An admin/operator can:
   - Add or restock products in a slot.
   - Refill cash denominations in the machine's cash box.
   - Collect cash from the machine (resetting or reducing available denominations).

### 2. Customer Purchase Flow
- Only one customer or admin interaction may occur at a time.
- **Browsing & Selection (Idle):**
   - The user selects a product slot and a desired quantity (must be positive).
   - Reject if the slot does not exist or has insufficient stock.
   - Once a valid product and quantity are selected, the machine enters the payment phase for that selection.
- **Inserting Money (Payment):**
   - The user may insert cash one coin/note at a time using supported denominations (e.g., 1, 2, 5, 10, 20, 50, 100). Reject unsupported denominations.
   - Track the running total inserted for the current transaction.
   - Allow the user to cancel at any point before dispensing and receive a full refund of the cash they inserted, returning the machine to idle.
- **Completing the Purchase & Dispensing:**
   - When the user triggers dispense/confirm (or automatically once sufficient funds are inserted):
      - Reject if total inserted is less than `unitPrice * quantity` (keeping the user in the payment phase so they can insert more money or cancel).
      - Verify the machine can return exact change using the available denominations in its cash box combined with the cash inserted for this transaction.
      - If exact change cannot be made, reject the purchase, refund the user's inserted cash in full, leave inventory untouched, and return the machine to idle.
      - If valid, deduct the purchased quantity from the slot, update the cash box denominations, return the dispensed items along with the exact change breakdown (map of denomination -> count), and transition back to idle (or out-of-service/empty if no products remain).

### 3. Invalid State Actions
- Operations that do not belong to the current state must be rejected cleanly (for example: inserting money before selecting a product, selecting a new product mid-payment, or cancelling when idle).
- Admin operations (restock, collect/refill cash) must not execute mid-transaction while a customer is actively paying or dispensing.

---

## Non-Functional & Edge-Case Requirements
- **Concurrency Safety:** Only one customer or admin operation may execute on the machine at a time, preventing corrupted balances, negative stock, or interleaved cancellations during dispense.
- **Transactional Atomicity:** A failed dispense (insufficient funds, out of stock, or unable to make exact change) must never deduct inventory or corrupt the cash box.
- **Monetary Precision:** Represent all prices, balances, and denominations using exact integer units (no floating-point arithmetic).

---

## Scenarios to Verify in `Main.java`
1. **Happy Path:** Select product with quantity > 1, insert multiple denominations totaling more than the price, dispense items, verify exact change denominations returned, verify inventory and cash box updated accurately, and verify machine returns to idle.
2. **Exact Payment (Zero Change):** Pay exact total and verify empty change breakdown.
3. **Cancellation & Refund:** Select a product, insert several coins/notes, cancel, verify exact inserted denominations are refunded, stock is unchanged, and machine returns to idle.
4. **Negative Edge Cases:**
   - Selecting an invalid code, zero/negative quantity, or quantity exceeding stock.
   - Inserting money in idle state or selecting a second product while already in payment state.
   - Insufficient balance on confirm (machine stays in payment state, allowing user to add more money and succeed).
   - Unable to make exact change (verify full refund, stock untouched, machine returns to idle).
   - Admin attempting to restock or collect cash during an active customer transaction.