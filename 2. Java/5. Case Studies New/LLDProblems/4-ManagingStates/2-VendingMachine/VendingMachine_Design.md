# Vending Machine -- LLD

## Table of Contents
- [1. Domain Notes](#1-domain-notes)
- [2. Requirements](#2-requirements)
- [3. Core Entities (Top-Down)](#3-core-entities-top-down)
- [4. Entity Details](#4-entity-details)
- [5. Interaction Flows](#5-interaction-flows)
- [6. Design Patterns](#6-design-patterns)
- [7. Concurrency](#7-concurrency)

---

## 1. Domain Notes

```
A VendingMachine dispenses products from slots. Each slot holds one product type
with a price and a quantity. Users insert money, select a product, and the machine
dispenses it and returns change.

This is NOT the coffee vending machine (which mixes ingredients from recipes).
This is a general-purpose vending machine: Coke, Chips, Water, Candy -- each
product is a physical item in a slot with a fixed price.

Key differences from CoffeeVendingMachine:
  Coffee: recipes with ingredients (Decorator pattern for add-ons)
  Vending: products in slots with quantities (Inventory pattern for stock)

Inventory Management (from InventoryManagementSystem):
  Product: id, name, price, lowStockThreshold
  Slot: holds a Product + quantity (AtomicInteger for CAS-based stock deduction)
  Inventory: Map<String, Slot> -- tracks all slots, fires low-stock observer alerts
  Restocking: addStock(slotId, quantity) -- increment stock
  CAS deduction: slot.tryDispense() uses compareAndSet -- same pattern as StockEntry

Change Management (from ATM):
  Chain of Responsibility for denomination-based change dispensing.
  Each DenominationHandler has its own stock of coins/notes.
  Handler tries to use as many of its denomination as stock allows,
  passes remainder to next smaller denomination.
  Same pattern as ATM's CashHandler chain.

State Pattern drives the transaction:
  IdleState: machine is waiting. Accepts selectProduct().
  ProductSelectedState: product chosen. Accepts insertMoney().
    Tracks running balance. When balance >= price, transitions to DispensingState.
  DispensingState: deducts stock, dispenses product, returns change.
    Transitions back to IdleState.

  Each state handles the same actions differently:
    IdleState.insertMoney()           -> "Select a product first"
    ProductSelectedState.insertMoney() -> accepts, adds to balance
    DispensingState.insertMoney()     -> "Please wait, dispensing"

PaymentProcessor + PaymentModeStrategy (from ParkingLot):
  Cash: money physically inserted, always valid
  Card/UPI: validate, process
  Idempotency via processed request tracking

Observer for low-stock alerts:
  When stock drops below threshold after dispense, notify observers.
  LowStockAlert logs the warning.
  Restock observer could auto-trigger replenishment.

Interview approach:
  1. Identify entities: Machine, Product, Slot, Inventory
  2. State Pattern: Idle -> ProductSelected -> Dispensing -> Idle
  3. Chain of Responsibility for change (from ATM)
  4. CAS stock deduction (from InventoryManagement's StockEntry)
  5. Observer for low-stock alerts
  6. PaymentProcessor (from ParkingLot)
```

---

## 2. Requirements

### Functional
1. Display available items with prices and stock status
2. Accept coins/notes (multiple denominations)
3. User selects a product, inserts money, machine dispenses
4. Return change using denomination chain (like ATM)
5. Handle insufficient funds -- reject and return money
6. Handle out-of-stock -- reject selection
7. Track inventory per slot -- support restocking
8. Notify when stock runs low (observer)
9. Allow easy addition of new products or payment types

### Non-Functional
1. State machine prevents invalid operations
2. CAS-based stock deduction (no double-dispense)
3. Chain of Responsibility for change with per-denomination stock
4. Extensible payment modes via Strategy
5. Decoupled alerts via Observer

---

## 3. Core Entities (Top-Down)

```
VendingMachine (orchestrator -- delegates to current state)
  |-- VendingMachineState (interface -- State Pattern)
  |     |-- IdleState            (waiting for product selection)
  |     |-- ProductSelectedState (waiting for payment, tracks balance)
  |     +-- DispensingState      (dispenses product, returns change)
  |-- Inventory
  |     |-- Map<String, Slot> slots
  |     |-- Slot (productId, Product, AtomicInteger quantity)
  |     +-- List<InventoryObserver> observers (low-stock alerts)
  |-- Product (id, name, price, lowStockThreshold)
  |-- DenominationHandler chain (Chain of Responsibility -- ATM style)
  |     +-- ChangeChainBuilder
  |-- PaymentProcessor + PaymentModeStrategy (ParkingLot style)
  +-- Enums: PaymentStatus

Observer: InventoryObserver -> LowStockAlert
```

---

## 4. Entity Details

### Product

| Field/Method | Description |
|---|---|
| `String id` | Unique product identifier (e.g., "COKE", "CHIPS") |
| `String name` | Display name |
| `int priceRs` | Price in rupees |
| `int lowStockThreshold` | Below this -> fire low-stock alert |

```
Products are DATA -- not subclasses.
Adding a new product = new Product instance + addSlot(). No new classes.

Example products:
  COKE:    "Coca Cola"    Rs 40   threshold=3
  CHIPS:   "Lays Chips"   Rs 30   threshold=5
  WATER:   "Water Bottle" Rs 20   threshold=5
  CANDY:   "Kit Kat"      Rs 25   threshold=3
```

### Slot

| Field/Method | Description |
|---|---|
| `String slotId` | Slot identifier (e.g., "A1", "B2") |
| `Product product` | What product this slot holds |
| `AtomicInteger quantity` | Current stock -- CAS-based deduction |
| `tryDispense()` | CAS decrement: if stock > 0, decrement and return true. Same as StockEntry.removeQuantity(1). |
| `addStock(amount)` | Increment stock (restocking) |
| `getQuantity()` | Current stock level |

```
CAS-based dispense (same pattern as InventoryManagement's StockEntry):
  while (true) {
      int current = quantity.get();
      if (current <= 0) return false;        // out of stock
      if (quantity.compareAndSet(current, current - 1)) return true;  // CAS win
  }
  Only one thread wins the last item. No double-dispense.
```

### Inventory

| Field/Method | Description |
|---|---|
| `Map<String, Slot> slots` | slotId -> Slot |
| `List<InventoryObserver> observers` | Low-stock alert listeners |
| `addSlot(slotId, product, initialQty)` | Register a new slot |
| `getSlot(slotId)` | Get slot by ID |
| `tryDispense(slotId)` | CAS decrement + fire low-stock if below threshold |
| `restock(slotId, quantity)` | Add stock to a slot |
| `displayInventory()` | Print all slots with product, price, stock |

### DenominationHandler (Chain of Responsibility -- from ATM)

| Field/Method | Description |
|---|---|
| `int denomination` | Rs 100, 50, 20, 10, 5, 2, 1 |
| `int stock` | How many coins/notes available |
| `DenominationHandler next` | Next smaller denomination |
| `dispense(amount, result)` | Use as many as stock allows, pass remainder to next |

```
Same pattern as ATM's CashHandler:
  Change = Rs 35
  Rs100: 35 < 100, skip -> next
  Rs50:  35 < 50, skip -> next
  Rs20:  35/20 = 1, stock has 10, dispense 1 (stock->9), remaining=15 -> next
  Rs10:  15/10 = 1, stock has 10, dispense 1 (stock->9), remaining=5 -> next
  Rs5:   5/5 = 1, stock has 10, dispense 1 (stock->9), remaining=0 -> done
  Result: {20=1, 10=1, 5=1}
```

### VendingMachineState (interface -- State Pattern)

| Method | Description |
|---|---|
| `selectProduct(machine, slotId)` | Handle product selection |
| `insertMoney(machine, amount)` | Handle money insertion |
| `dispense(machine)` | Handle product dispensing |
| `cancelTransaction(machine)` | Handle cancellation -- return inserted money |

### IdleState

| Action | Behavior |
|---|---|
| `selectProduct(slotId)` | Check slot exists + in stock -> set selected -> transition to ProductSelectedState |
| `insertMoney(amount)` | Reject: "Select a product first" |
| `dispense()` | Reject: "Select a product first" |
| `cancelTransaction()` | Reject: "No active transaction" |

### ProductSelectedState

| Action | Behavior |
|---|---|
| `selectProduct(slotId)` | Reject: "Product already selected. Cancel first." |
| `insertMoney(amount)` | Add to balance. If balance >= price -> transition to DispensingState, auto-dispense. |
| `dispense()` | Reject: "Insert money first. Rs X more needed." |
| `cancelTransaction()` | Return all inserted money via change chain, transition to IdleState |

### DispensingState

| Action | Behavior |
|---|---|
| `selectProduct(slotId)` | Reject: "Please wait, dispensing" |
| `insertMoney(amount)` | Reject: "Please wait, dispensing" |
| `dispense()` | CAS deduct stock -> dispense product -> return change via chain -> back to Idle |
| `cancelTransaction()` | Reject: "Please wait, dispensing" |

---

## 5. Interaction Flows

### Happy Path: Buy Coke for Rs 40, pay Rs 50

```
State: IDLE

1. machine.displayInventory()
   -> A1: Coca Cola     Rs 40  [qty: 10]
      B1: Lays Chips    Rs 30  [qty: 5]
      C1: Water Bottle  Rs 20  [qty: 8]

2. machine.selectProduct("A1")
   -> IdleState.selectProduct():
      a. Slot A1 exists, product = Coke, qty = 10 -> OK
      b. Set selectedSlot = A1
      c. Transition to ProductSelectedState
      d. Print: "Coca Cola selected. Please insert Rs 40"
   State: PRODUCT_SELECTED

3. machine.insertMoney(50)
   -> ProductSelectedState.insertMoney():
      a. balance += 50 (total = 50)
      b. 50 >= 40 -> enough money
      c. Transition to DispensingState, auto-dispense
   State: DISPENSING

4. DispensingState.dispense():
   a. inventory.tryDispense("A1")       -- CAS: qty 10 -> 9
   b. Print: "Dispensing Coca Cola..."
   c. change = 50 - 40 = 10
   d. chain.dispense(10, result)        -- {10=1}
   e. Print: "Change Rs 10: 1 x Rs10"
   f. Check low stock: 9 > 3 -> no alert
   g. Transition to IdleState
   State: IDLE
```

### Cancel Transaction -- return money

```
State: PRODUCT_SELECTED (user inserted Rs 30 for a Rs 40 item)

1. machine.cancelTransaction()
   -> ProductSelectedState.cancelTransaction():
      a. Return Rs 30 via change chain
      b. Clear selectedSlot, balance
      c. Transition to IdleState
      d. Print: "Transaction cancelled. Returning Rs 30"
```

### Out of Stock

```
State: IDLE
  machine.selectProduct("B1")
  -> B1 qty = 0
  -> "Lays Chips is out of stock."
  -> Stay in IdleState
```

### Low Stock Alert

```
After dispensing from slot A1:
  qty drops from 4 to 3
  3 <= threshold (3) -> notify observers
  LowStockAlert: "[LOW STOCK] Coca Cola in slot A1: 3 remaining (threshold: 3)"
```

### Restocking

```
machine.restock("A1", 20)
  -> slot A1 qty: 3 -> 23
  -> Print: "Restocked A1 (Coca Cola): +20, total 23"
```

---

## 6. Design Patterns

| Pattern | Where | Why |
|---------|-------|-----|
| **State** | IdleState, ProductSelectedState, DispensingState | Same actions, different behavior per state |
| **Chain of Responsibility** | DenominationHandler chain for change | Per-denomination stock, same as ATM |
| **Strategy** | PaymentModeStrategy: Cash, Card | Pluggable payment modes |
| **Observer** | InventoryObserver / LowStockAlert | Decoupled low-stock detection |
| **CAS (Compare-and-Swap)** | Slot.tryDispense() via AtomicInteger | Lock-free stock deduction, no double-dispense |

### Comparison with ATM and CoffeeVendingMachine

| Aspect | ATM | CoffeeVendingMachine | VendingMachine |
|--------|-----|---------------------|----------------|
| What it dispenses | Cash | Coffee (from recipe) | Products (from slots) |
| Stock model | Cash denominations in ATM | Ingredients (coffee, milk) | Products per slot |
| Change | Chain of Responsibility | Greedy loop (V1) / Chain (V2) | Chain of Responsibility |
| State pattern | Idle, CardInserted, Authenticated, Dispense | Idle, CoffeeSelected, Dispensing | Idle, ProductSelected, Dispensing |
| Customization | N/A | Decorator (add-ons) | N/A (fixed products) |
| CAS | N/A | N/A | Slot.tryDispense() |

---

## 7. Concurrency

| Component | Mechanism | Why |
|---|---|---|
| `VendingMachine.lock` | `synchronized` | Atomic state transitions |
| `Slot.quantity` | `AtomicInteger` CAS | Lock-free stock deduction -- no double-dispense |
| `DenominationHandler.stock` | Mutated inside machine lock | Change dispensing is per-transaction |
| `observers` | `CopyOnWriteArrayList` | Safe iteration during low-stock notification |
| `PaymentProcessor.processedRequests` | `ConcurrentHashMap.newKeySet()` | Thread-safe idempotency |

```
Why CAS on Slot.quantity?
  Two users might try to buy the last item simultaneously.
  CAS ensures only one wins the decrement. The other gets "out of stock."
  Same pattern as InventoryManagement's StockEntry.removeQuantity().

Why machine-level lock on top of CAS?
  State transitions must be atomic:
    "check state + check stock + deduct + dispense + return change"
  CAS handles the stock part lock-free.
  The machine lock serializes the full transaction flow.
```

### Project Structure
```
vendingmachine/
|-- state/
|   |-- VendingMachineState.java     (interface: selectProduct, insertMoney, dispense, cancel)
|   |-- IdleState.java               (accepts selection, rejects payment)
|   |-- ProductSelectedState.java    (accepts payment, tracks balance, supports cancel)
|   +-- DispensingState.java         (CAS deduct, dispense, change via chain)
|-- entities/
|   |-- VendingMachine.java          (orchestrator: delegates to currentState)
|   |-- Product.java                 (id, name, price, lowStockThreshold)
|   |-- Slot.java                    (product + AtomicInteger quantity + CAS tryDispense)
|   +-- Inventory.java               (slot registry + restock + observer alerts)
|-- chain/
|   |-- DenominationHandler.java     (per-denomination with stock -- ATM pattern)
|   +-- ChangeChainBuilder.java      (builds Rs100->Rs50->Rs20->Rs10->Rs5->Rs2->Rs1)
|-- payment/
|   |-- PaymentModeStrategy.java     (interface: validate, pay)
|   |-- CashPayment.java
|   |-- CardPayment.java
|   |-- PaymentProcessor.java        (idempotency + orchestration)
|   +-- PaymentResult.java
|-- observer/
|   |-- InventoryObserver.java       (interface: onLowStock)
|   +-- LowStockAlert.java          (concrete: logs low stock)
|-- enums/
|   +-- PaymentStatus.java
+-- Main.java
```
