# Restaurant Management System V1 -- LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Domain Notes](#2-domain-notes)
- [3. Requirements](#3-requirements)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Interaction Flows](#6-interaction-flows)
- [7. Design Patterns](#7-design-patterns)
- [8. Concurrency](#8-concurrency)
- [9. V1 Limitations (Addressed in V2)](#9-v1-limitations-addressed-in-v2)

---

## 1. Problem Statement

Design a multi-branch restaurant system with table management (walk-in and reservations), order processing, synchronous kitchen preparation, billing, and payment. V1 is the "start here in the interview" version -- simple, correct, synchronous.

---

## 2. Domain Notes

```
V1 is the synchronous, single-threaded-correct version.
Everything works, but nothing is async or concurrent.

A Restaurant has multiple Branches.
A Branch owns a Menu (flat list of MenuItems), Tables, Staff, Reservations, and Orders.
A Table has capacity, status (AVAILABLE/RESERVED/OCCUPIED), and an assigned Waiter.
A Customer makes a Reservation (links customer to table at a date/time).
Walk-in customers are seated directly at an available table.

An Order belongs to a Table and has OrderItems (menuItem + quantity).
Order has a whole-order status: PLACED -> IN_PROGRESS -> READY -> SERVED -> PAID.
  All items transition together (V2 adds per-item tracking).

Chef prepares the whole order synchronously. Caller blocks until done.
Waiter serves the order synchronously. Called explicitly by Branch.
  V2 makes both async via BlockingQueue + Observer + SingleThreadExecutor.

Billing is a simple total (sum of item subtotals). No tax, no service charge.
  V2 adds Decorator: BaseBill + TaxDecorator + ServiceChargeDecorator.

Payment is a simple pay() call. No strategy.
  V2 adds PaymentModeStrategy (Card, Cash).

After payment, the table is freed (AVAILABLE) and the order is removed.

V1 has NO:
  - Per-item state machine (V2: ORDERED -> PREPARING -> READY -> SERVED per item)
  - Kitchen queue / chef thread pool (V2: BlockingQueue + FixedThreadPool)
  - Observer pattern (V2: Waiter as RestaurantObserver with async serve)
  - Billing decorator (V2: BaseBill + Tax + ServiceCharge)
  - Payment strategy (V2: Card/Cash strategies)
  - ConcurrentHashMap / CopyOnWriteArrayList (V1 uses plain HashMap/ArrayList)
```

---

## 3. Requirements

### Functional
1. Restaurant has multiple branches, each with its own menu and tables
2. Tables have capacity and seating arrangement (INDOOR, OUTDOOR, PRIVATE, BAR)
3. Support walk-in seating and table reservations (with cancellation)
4. Waiter assigned to table on seating
5. Create orders for occupied tables, add items from menu
6. Chef prepares order synchronously
7. Waiter serves order synchronously
8. Generate bill (simple total) and process payment
9. Free table after payment

### Non-Functional
1. Simple, correct, synchronous
2. Clear entity model -- foundation for V2
3. Extensible structure (V2 adds async, patterns)

---

## 4. Core Entities (Top-Down)

```
Restaurant
  +-- Branch (menu, tables, staff, reservations, orders)
        |-- Menu -> Map<id, MenuItem>
        |-- Table (id, capacity, arrangement, status, assignedWaiter)
        |-- Reservation (customer, table, dateTime, status)
        |-- Order -> List<OrderItem>
        |     +-- OrderItem (menuItem, qty) -- no per-item status in V1
        |-- Staff
        |     |-- Chef (prepareOrder: synchronous, blocks)
        |     +-- Waiter (serveOrder: synchronous, explicit call)
        +-- Customer (name, phone)
```

---

## 5. Entity Details

### Branch

| Field/Method | Description |
|---|---|
| `Menu menu` | Flat menu -- map of MenuItems |
| `Map<String, Table> tables` | tableId -> Table |
| `Map<String, Reservation> reservations` | resId -> Reservation |
| `Map<String, Order> activeOrders` | orderId -> Order |
| `List<Chef> chefs, List<Waiter> waiters` | Staff roster |
| `reserveTable(customer, tableId, dateTime)` | synchronized -- set RESERVED, create reservation |
| `cancelReservation(resId)` | Remove reservation, table -> AVAILABLE |
| `seatReservation(resId, waiter)` | Table -> OCCUPIED, assign waiter |
| `seatWalkIn(tableId, waiter)` | AVAILABLE -> OCCUPIED, assign waiter |
| `createOrder(tableId) -> Order` | Validate OCCUPIED, create empty order |
| `prepareOrder(orderId)` | PLACED -> IN_PROGRESS -> chef.prepareOrder() -> READY |
| `serveOrder(orderId)` | READY -> SERVED, waiter.serveOrder() |
| `generateBill(orderId) -> double` | Simple sum of item subtotals |
| `pay(orderId)` | SERVED -> PAID, free table, remove order |

### Table

| Field/Method | Description |
|---|---|
| `String id` | Table number |
| `int capacity` | Max people |
| `SeatingArrangement arrangement` | INDOOR, OUTDOOR, PRIVATE, BAR |
| `TableStatus status` | AVAILABLE, RESERVED, OCCUPIED |
| `Waiter assignedWaiter` | Set on seating, cleared on payment |

### Order

| Field/Method | Description |
|---|---|
| `String id` | UUID |
| `Table table` | Which table |
| `List<OrderItem> items` | All items in this order |
| `OrderStatus status` | PLACED -> IN_PROGRESS -> READY -> SERVED -> PAID |
| `transition(expected, next)` | Validate and transition |
| `getTotal() -> double` | Sum of item subtotals |

### OrderItem (inner class in V1 -- simple value)

| Field/Method | Description |
|---|---|
| `MenuItem menuItem` | What was ordered |
| `int quantity` | How many |
| `getSubtotal()` | price x quantity |

```
V1 limitation: OrderItem has NO status. The whole order transitions together.
V2 promotes OrderItem to its own class with ORDERED -> PREPARING -> READY -> SERVED.
```

---

## 6. Interaction Flows

### Reserve + Seat + Order + Prepare + Serve + Pay

```
1. reserveTable(alice, "T1", dateTime)
   -> synchronized: table AVAILABLE? -> set RESERVED, create Reservation

2. seatReservation(resId, waiter)
   -> table RESERVED -> OCCUPIED, assign waiter

3. createOrder("T1")
   -> validate OCCUPIED -> create empty Order(PLACED)

4. order.addItem(menu.getItem("BC"), 2) -- 2x Butter Chicken
   order.addItem(menu.getItem("GJ"), 1) -- 1x Gulab Jamun

5. prepareOrder(orderId)
   -> PLACED -> IN_PROGRESS
   -> chef.prepareOrder(order) -- BLOCKS until done
   -> IN_PROGRESS -> READY

6. serveOrder(orderId)
   -> READY -> SERVED
   -> waiter.serveOrder(order) -- synchronous

7. generateBill(orderId)
   -> validate SERVED
   -> total = sum of item subtotals
   -> print bill

8. pay(orderId)
   -> SERVED -> PAID
   -> table -> AVAILABLE, clear waiter
   -> remove from activeOrders
```

### Walk-in Flow

```
1. seatWalkIn("T2", waiter)
   -> table AVAILABLE -> OCCUPIED, assign waiter
   -> (skip reservation step)

2-8: same as above
```

### Cancel Reservation

```
cancelReservation(resId)
   -> remove from map
   -> reservation status -> CANCELLED
   -> table -> AVAILABLE
```

---

## 7. Design Patterns

| Pattern | Used? | Notes |
|---|---|---|
| Facade | Yes | Branch is the facade -- single entry point for all operations |
| State Machine | Yes (simple) | Order-level status enum with transition() validation |
| Observer | No | V2 adds: Waiter as RestaurantObserver |
| Decorator | No | V2 adds: BaseBill + TaxDecorator + ServiceChargeDecorator |
| Strategy | No | V2 adds: PaymentModeStrategy (Card, Cash) |
| Producer-Consumer | No | V2 adds: BlockingQueue kitchen + FixedThreadPool chefs |

---

## 8. Concurrency

| Component | Mechanism | Notes |
|---|---|---|
| `Branch.reserveTable()` | `synchronized` | Prevent double-reservation on same table |
| All other operations | Not synchronized | V1 is single-threaded safe. V2 adds ConcurrentHashMap, CopyOnWriteArrayList. |

```
V1 is NOT thread-safe for concurrent orders across tables.
V2 adds:
  - ConcurrentHashMap for tables, reservations, activeOrders
  - CopyOnWriteArrayList for observers
  - synchronized on Order.transition() for atomic state changes
  - BlockingQueue for kitchen (producer-consumer)
```

---

## 9. V1 Limitations (Addressed in V2)

| Limitation | V1 | V2 Fix |
|---|---|---|
| Order granularity | Whole order transitions together | Per-OrderItem status (ORDERED -> PREPARING -> READY -> SERVED) |
| Kitchen model | Synchronous, blocking | BlockingQueue + FixedThreadPool of chefs (async parallel) |
| Waiter serving | Explicit call by Branch | Observer: Waiter auto-serves on ORDER_READY notification |
| Billing | Simple sum (no taxes/charges) | Decorator: BaseBill + TaxDecorator + ServiceChargeDecorator |
| Payment | Direct pay(), no abstraction | PaymentModeStrategy: Card, Cash (pluggable) |
| Notifications | None | Observer pattern: RestaurantObserver on ORDER_READY, PAYMENT_COMPLETED |
| Thread safety | Only reserveTable synchronized | ConcurrentHashMap, CopyOnWriteArrayList, synchronized transitions |

### Project Structure (V1)
```
restaurantmanagementsystemv1/
|-- entities/
|   |-- Restaurant.java       (chain -- has branches)
|   |-- Branch.java            (facade -- menu, tables, staff, orders, reservations)
|   |-- Menu.java              (flat map of MenuItems)
|   |-- MenuItem.java          (id, name, price)
|   |-- Table.java             (capacity, arrangement, status, waiter)
|   |-- Customer.java          (name, phone)
|   |-- Reservation.java       (customer, table, dateTime, status)
|   |-- Order.java             (table, items, status, transition())
|   |-- Staff.java             (abstract: id, name)
|   |-- Chef.java              (synchronous prepareOrder)
|   +-- Waiter.java            (synchronous serveOrder)
|-- enums/
|   |-- TableStatus.java       (AVAILABLE, RESERVED, OCCUPIED)
|   |-- OrderStatus.java       (PLACED, IN_PROGRESS, READY, SERVED, PAID)
|   |-- ReservationStatus.java (CONFIRMED, CANCELLED)
|   +-- SeatingArrangement.java (INDOOR, OUTDOOR, PRIVATE, BAR)
+-- Main.java                  (reservation + walk-in + order lifecycle demo)
```
