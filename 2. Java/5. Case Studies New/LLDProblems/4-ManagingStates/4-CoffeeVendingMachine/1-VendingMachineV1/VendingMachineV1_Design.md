# Vending Machine V1 -- LLD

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
A VendingMachine is the top-level orchestrator.
  It owns an Inventory, a menu of CoffeeRecipes, and a state machine.
  Users interact via: selectCoffee(type) -> insertMoney(amount) -> dispense().

A CoffeeRecipe is DATA -- not a class hierarchy.
  Each recipe has a name, a price, and a Map<Ingredient, Integer> of required quantities.
  Espresso, Cappuccino, Latte are different recipes, not different classes.
  Adding a new coffee type = adding a new recipe to the menu. Zero code changes.

Ingredient is an enum: COFFEE, MILK, WATER, SUGAR.
  The Inventory tracks stock per ingredient.

State Pattern drives the machine:
  IdleState: accepts selectCoffee(). Rejects insertMoney(), dispense().
  CoffeeSelectedState: accepts insertMoney(). Rejects selectCoffee(), dispense().
    Tracks how much money has been inserted so far.
    When enough money is inserted, auto-transitions to DispensingState.
  DispensingState: makes the coffee, deducts inventory, dispenses change.
    Transitions back to IdleState when done.

  Each state implements the same VendingMachineState interface.
  Invalid actions in a state print an error (not throw) -- same pattern as ATM.
  The VendingMachine holds a currentState reference and delegates all actions to it.

PaymentProcessor + PaymentModeStrategy -- same pattern as ParkingLot:
  PaymentModeStrategy interface: validate(), pay(amount).
  CashPayment: validate checks denomination. pay() accepts cash.
  CardPayment: validate checks card number. pay() processes card.
  PaymentProcessor: idempotency check -> validate() -> pay().

Cash change dispensing (V1): simple greedy loop.
  Sorted denominations [100, 50, 20, 10, 5].
  For each: count = remaining / denom, remaining = remaining % denom.
  V2 upgrades this to Chain of Responsibility with per-denomination stock.

Inventory:
  Map<Ingredient, Integer> stock.
  hasEnough(recipe): checks all ingredients have sufficient stock.
  deduct(recipe): atomically deducts all ingredients.
  Observer notifications when any ingredient drops below threshold.

Observer: InventoryObserver.onLowStock(ingredient, remaining, threshold).
  LowStockAlert is a concrete observer that logs the alert.

Interview approach:
  1. Identify entities: Machine, Recipe, Ingredient, Inventory
  2. State Pattern: Idle -> CoffeeSelected -> Dispensing -> Idle
  3. PaymentProcessor + Strategy (from ParkingLot)
  4. Greedy change for cash
  5. Inventory with Observer for low stock
  6. Thread safety: synchronized on machine for state transitions
```

---

## 2. Requirements

### Functional
1. Support different coffee types: espresso, cappuccino, latte
2. Each type has a price and recipe (ingredients + quantities)
3. Display menu with available options and prices
4. User selects coffee, inserts money, machine dispenses
5. Dispense change if overpaid (cash)
6. Track ingredient inventory, notify when running low
7. Handle concurrent requests with thread safety

### Non-Functional
1. State machine prevents invalid operations (can't pay before selecting)
2. Extensible -- new coffee types = new recipe data, not new classes
3. Payment modes are pluggable via Strategy
4. Inventory alerts are decoupled via Observer

---

## 3. Core Entities (Top-Down)

```
VendingMachine (orchestrator -- delegates to current state)
  |-- VendingMachineState (interface -- State Pattern)
  |     |-- IdleState
  |     |-- CoffeeSelectedState
  |     +-- DispensingState
  |-- Map<CoffeeType, CoffeeRecipe> menu        (available coffees)
  |-- Inventory                                  (ingredient stock)
  |     +-- List<InventoryObserver> observers    (low-stock alerts)
  |-- PaymentProcessor                           (idempotency + orchestration)
  |     +-- PaymentModeStrategy (interface)      (Cash, Card)
  +-- ChangeDispenser                            (greedy denomination loop)

Enums: CoffeeType (ESPRESSO, CAPPUCCINO, LATTE), Ingredient (COFFEE, MILK, WATER, SUGAR)
Observer: InventoryObserver -> LowStockAlert
```

---

## 4. Entity Details

### VendingMachine

| Field/Method | Description |
|---|---|
| `Map<CoffeeType, CoffeeRecipe> menu` | Available coffee types and their recipes |
| `Inventory inventory` | Ingredient stock |
| `VendingMachineState currentState` | Current state -- all actions delegated here |
| `CoffeeRecipe selectedRecipe` | Set by CoffeeSelectedState, cleared after dispense |
| `Object lock` | Per-machine lock for state transitions |
| `setState(state)` | Transition to a new state |
| `selectCoffee(type)` | Delegates to currentState.selectCoffee() |
| `insertMoney(amount)` | Delegates to currentState.insertMoney() |
| `dispense()` | Delegates to currentState.dispense() |
| `displayMenu()` | Prints available coffees with prices and stock status |

### VendingMachineState (interface -- State Pattern)

| Method | Description |
|---|---|
| `selectCoffee(machine, type)` | Handle coffee selection |
| `insertMoney(machine, amount)` | Handle money insertion |
| `dispense(machine)` | Handle coffee dispensing |

```
Why State Pattern here (but not in TrafficControlSystem)?
  Each state has DIFFERENT BEHAVIOR for the same action:
    IdleState.insertMoney()         -> "Select a coffee first"
    CoffeeSelectedState.insertMoney() -> accepts money, tracks total
    DispensingState.insertMoney()   -> "Please wait, dispensing"

  In TrafficControlSystem, states were just display values (GREEN/YELLOW/RED).
  Here, states are genuine behavioral differences.
```

### IdleState

| Action | Behavior |
|---|---|
| `selectCoffee(type)` | Check menu + inventory -> set selectedRecipe -> transition to CoffeeSelectedState |
| `insertMoney(amount)` | Reject: "Select a coffee first" |
| `dispense()` | Reject: "Select a coffee first" |

### CoffeeSelectedState

| Action | Behavior |
|---|---|
| `selectCoffee(type)` | Reject: "Coffee already selected" (or allow change -- design decision) |
| `insertMoney(amount)` | Add to running total. If total >= price -> transition to DispensingState |
| `dispense()` | Reject: "Insert money first. Need Rs X more" |

### DispensingState

| Action | Behavior |
|---|---|
| `selectCoffee(type)` | Reject: "Please wait, dispensing" |
| `insertMoney(amount)` | Reject: "Please wait, dispensing" |
| `dispense()` | Deduct inventory -> dispense coffee -> calculate change -> transition to IdleState |

### CoffeeRecipe

| Field/Method | Description |
|---|---|
| `CoffeeType type` | ESPRESSO, CAPPUCCINO, LATTE |
| `String name` | Display name |
| `int priceRs` | Price in rupees |
| `Map<Ingredient, Integer> ingredients` | Required quantities per ingredient |

```
Recipes are DATA, not class hierarchies:
  ESPRESSO:    coffee=30, water=50               Rs 100
  CAPPUCCINO:  coffee=30, milk=100, water=50     Rs 150
  LATTE:       coffee=20, milk=150, water=30     Rs 130

Adding a new coffee = one new entry in the menu map. No new classes.
```

### Ingredient (enum)

```
COFFEE, MILK, WATER, SUGAR
```

### CoffeeType (enum)

```
ESPRESSO, CAPPUCCINO, LATTE
```

### Inventory

| Field/Method | Description |
|---|---|
| `Map<Ingredient, Integer> stock` | Current stock per ingredient |
| `int lowStockThreshold` | Below this -> fire alert |
| `List<InventoryObserver> observers` | Low-stock listeners |
| `hasEnough(recipe)` | Check all ingredients have sufficient stock |
| `deduct(recipe)` | Subtract all ingredient quantities atomically |
| `restock(ingredient, amount)` | Add stock |

### ChangeDispenser

| Field/Method | Description |
|---|---|
| `int[] denominations` | Sorted descending: [100, 50, 20, 10, 5] |
| `dispenseChange(amount)` | Greedy loop: for each denom, count = amount/denom |

```
Example: change = Rs 65
  100: 65 < 100, skip
  50:  65/50 = 1, remaining = 15
  20:  15 < 20, skip
  10:  15/10 = 1, remaining = 5
  5:   5/5 = 1, remaining = 0
  Result: {50=1, 10=1, 5=1}
```

### PaymentProcessor (same as ParkingLot)

| Field/Method | Description |
|---|---|
| `Set<String> processedRequests` | Idempotency tracking |
| `processPayment(strategy, requestId, amount)` | Idempotency -> validate() -> pay() |

### PaymentModeStrategy (interface)

| Method | Description |
|---|---|
| `validate()` | Check payment details are valid |
| `pay(amount)` | Process the payment, return PaymentResult |

### InventoryObserver (interface)

| Method | Description |
|---|---|
| `onLowStock(ingredient, remaining, threshold)` | Fired when stock drops below threshold |

---

## 5. Interaction Flows

### Happy Path: Buy a Cappuccino with Cash

```
State: IDLE

1. user calls machine.displayMenu()
   -> prints: ESPRESSO Rs100, CAPPUCCINO Rs150, LATTE Rs130

2. user calls machine.selectCoffee(CAPPUCCINO)
   -> IdleState.selectCoffee():
      a. Check menu has CAPPUCCINO -> yes
      b. Check inventory has enough (coffee=30, milk=100, water=50) -> yes
      c. Set machine.selectedRecipe = cappuccino recipe
      d. Transition to CoffeeSelectedState
      e. Print: "Cappuccino selected. Please insert Rs 150"
   State: COFFEE_SELECTED

3. user calls machine.insertMoney(100)
   -> CoffeeSelectedState.insertMoney():
      a. moneyInserted += 100 (total = 100)
      b. 100 < 150 -> "Rs 50 more needed"
   State: COFFEE_SELECTED

4. user calls machine.insertMoney(100)
   -> CoffeeSelectedState.insertMoney():
      a. moneyInserted += 100 (total = 200)
      b. 200 >= 150 -> enough money
      c. Transition to DispensingState
   State: DISPENSING

5. DispensingState auto-dispenses:
   a. inventory.deduct(cappuccino recipe)      -- deduct coffee=30, milk=100, water=50
   b. Print: "Dispensing Cappuccino..."
   c. change = 200 - 150 = 50
   d. changeDispenser.dispenseChange(50)       -- {50=1}
   e. Print: "Change: 1 x Rs50"
   f. If any ingredient below threshold -> notify observers
   g. Clear selectedRecipe
   h. Transition to IdleState
   State: IDLE
```

### Invalid Operations

```
State: IDLE
  machine.insertMoney(100)  -> "Select a coffee first"
  machine.dispense()        -> "Select a coffee first"

State: COFFEE_SELECTED
  machine.selectCoffee(X)   -> "Coffee already selected. Cancel first."
  machine.dispense()        -> "Insert money first. Need Rs X more"

State: DISPENSING
  machine.selectCoffee(X)   -> "Please wait, dispensing"
  machine.insertMoney(100)  -> "Please wait, dispensing"
```

### Out of Stock

```
State: IDLE
  machine.selectCoffee(CAPPUCCINO)
  -> IdleState.selectCoffee():
     a. Check inventory: milk = 20, need 100 -> NOT ENOUGH
     b. Print: "CAPPUCCINO is out of stock"
     c. Stay in IdleState
```

### Low Stock Alert

```
After dispensing:
  inventory.deduct(recipe): milk goes from 120 to 20
  20 < threshold (50) -> notify observers
  LowStockAlert.onLowStock(MILK, 20, 50):
    "[LOW STOCK] MILK: 20 remaining (threshold: 50)"
```

---

## 6. Design Patterns

| Pattern | Where | Why |
|---------|-------|-----|
| **State** | IdleState, CoffeeSelectedState, DispensingState | Same actions, different behavior per state. Invalid actions rejected cleanly. |
| **Strategy** | PaymentModeStrategy: Cash, Card | Pluggable payment modes. Same interface, different processing. |
| **Observer** | InventoryObserver / LowStockAlert | Decouple low-stock detection from alerting. New alert = new observer. |

### Why State Pattern here (not in TrafficControlSystem)?

```
VendingMachine:
  IdleState.insertMoney()           -> "Select a coffee first"
  CoffeeSelectedState.insertMoney() -> accepts money, tracks total
  DispensingState.insertMoney()     -> "Please wait"
  SAME METHOD, DIFFERENT BEHAVIOR. State Pattern is the right fit.

TrafficControlSystem:
  GREEN, YELLOW, RED are display values.
  A light doesn't "do" anything -- the controller does.
  State Pattern would be over-engineering.
```

---

## 7. Concurrency

| Component | Mechanism | Why |
|---|---|---|
| `VendingMachine.lock` | `synchronized` | Atomic state transitions -- select + insert + dispense must be serialized |
| `Inventory.stock` | Deducted inside machine lock | No separate inventory lock needed -- machine lock protects it |
| `PaymentProcessor.processedRequests` | `ConcurrentHashMap.newKeySet()` | Thread-safe idempotency tracking |
| `observers` | `CopyOnWriteArrayList` | Safe iteration during low-stock notification |

```
Why machine-level lock?
  State transitions must be atomic:
    "check state is COFFEE_SELECTED + check money >= price + deduct inventory + dispense"
  If two threads interleave, both could deduct inventory for the same stock.
  One lock per machine serializes all operations -- simple and correct.
```

### Project Structure
```
vendingmachine/
|-- state/
|   |-- VendingMachineState.java     (interface: selectCoffee, insertMoney, dispense)
|   |-- IdleState.java               (accepts selection, rejects payment/dispense)
|   |-- CoffeeSelectedState.java     (accepts payment, tracks total, auto-transitions)
|   +-- DispensingState.java         (makes coffee, deducts inventory, dispenses change)
|-- entities/
|   |-- VendingMachine.java          (orchestrator: delegates to currentState)
|   |-- CoffeeRecipe.java            (name, price, ingredient map)
|   |-- Inventory.java               (stock tracking + low-stock observer notifications)
|   +-- ChangeDispenser.java         (greedy denomination loop)
|-- enums/
|   |-- CoffeeType.java              (ESPRESSO, CAPPUCCINO, LATTE)
|   +-- Ingredient.java              (COFFEE, MILK, WATER, SUGAR)
|-- payment/
|   |-- PaymentModeStrategy.java     (interface: validate, pay)
|   |-- CashPayment.java             (cash processing)
|   |-- CardPayment.java             (card processing)
|   |-- PaymentProcessor.java        (idempotency + orchestration)
|   +-- PaymentResult.java           (status + message)
|-- observer/
|   |-- InventoryObserver.java       (interface: onLowStock)
|   +-- LowStockAlert.java          (concrete: logs low stock)
+-- Main.java
```
