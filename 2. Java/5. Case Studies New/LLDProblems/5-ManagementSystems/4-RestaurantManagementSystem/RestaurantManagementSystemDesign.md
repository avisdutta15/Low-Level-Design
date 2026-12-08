# Restaurant Management System — LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Domain Notes](#2-domain-notes)
- [3. Requirements](#3-requirements)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Staff](#6-staff)
- [7. Billing (Decorator Pattern)](#7-billing-decorator-pattern)
- [8. Payment (Strategy Pattern)](#8-payment-strategy-pattern)
- [9. Observer](#9-observer)
- [10. Interaction Flows](#10-interaction-flows)
- [11. PlantUML Class Diagram](#11-plantuml-class-diagram)
- [12. Design Patterns](#12-design-patterns)
- [13. Concurrency](#13-concurrency)
- [14. Quick Reference — Interview Flow](#14-quick-reference--interview-flow)
- [15. Comparison with Previous Systems](#15-comparison-with-previous-systems)

---

## 1. Problem Statement

Design a multi-branch restaurant management system that supports table management (walk-in and reservations), order processing with per-item state tracking, an async kitchen queue with chef workers, automatic waiter notification and serving via observer pattern, bill generation with stackable charges (decorator), and pluggable payment modes.

---

## 2. Domain Notes

```
A Restaurant has multiple Branches.
A Branch has a Menu, Tables, Staff (Chefs + Waiters), a kitchen queue, and manages Orders/Reservations.
A Menu is a flat map of MenuItems (id → MenuItem). No sections.
A Table has capacity, seating arrangement, status, and an assigned Waiter.
A Reservation links a Customer to a Table at a specific time. Removed from map on cancel.
An Order belongs to a Table and has OrderItems directly (flat, no meals/seats).
Each OrderItem has its own state machine: ORDERED → PREPARING → READY_FOR_PICKUP → SERVED.
Branch owns the kitchen queue (BlockingQueue) and chef thread pool directly — no separate KitchenService.
  Chef threads block on queue.take(), prepare item, then Branch calls notifyObservers(ORDER_READY).
Waiter implements RestaurantObserver. On ORDER_READY, submits a serve task to its SingleThreadExecutor.
  No explicit BlockingQueue in Waiter — the executor's internal queue handles FIFO.
Bill uses Decorator: BaseBill + TaxDecorator + ServiceChargeDecorator.
Payment via PaymentModeStrategy (card, cash).
Three async stages: kitchen queue → chef prepare → observer notify → waiter executor → served.
```

---

## 3. Requirements

### Functional
1. Restaurant has multiple branches, each with its own menu and tables
2. Tables have capacity and seating arrangement (INDOOR, OUTDOOR, PRIVATE, BAR)
3. Support walk-in seating and table reservations (with cancellation)
4. Waiter assigned to table on seating
5. Waiter creates order for a table, adds items from menu
6. Kitchen processes items via queue — chefs pull and prepare concurrently
7. Waiter automatically notified when items ready (observer) and serves them
8. Bill generated with tax and service charge (decorator)
9. Payment via pluggable strategy (card, cash)

### Non-Functional
1. Thread-safe — concurrent orders across tables
2. Kitchen queue handles multiple chefs in parallel
3. Waiter serve loop is async and FIFO
4. Observer notifications don't block kitchen threads
5. Extensible — new payment modes, bill decorators, observer types

---

## 4. Core Entities (Top-Down)

```
Restaurant
  └── Branch (menu, tables, staff, kitchen queue, orders, reservations, observers)
        ├── Menu → Map<id, MenuItem>
        ├── Table (id, capacity, arrangement, status, assignedWaiter)
        ├── Reservation (customer, table, dateTime, status)
        ├── Order → List<OrderItem>
        │     └── OrderItem (menuItem, qty, status with nextState())
        ├── Staff
        │     ├── Chef (prepareItem: ORDERED → PREPARING → READY)
        │     └── Waiter (observer: onEvent → executor.submit → READY → SERVED)
        └── Customer (id, name, phone)
```

---

## 5. Entity Details

### Restaurant

| Field/Method | Description |
|---|---|
| `String name` | Restaurant chain name |
| `Map<String, Branch> branches` | branchId → Branch |

### Branch (owns kitchen queue inline)

| Field/Method | Description |
|---|---|
| `String id` | Branch identifier |
| `String address` | Location |
| `Menu menu` | Flat menu |
| `Map<String, Table> tables` | ConcurrentHashMap — tableId → Table |
| `Map<String, Reservation> reservations` | ConcurrentHashMap — resId → Reservation |
| `Map<String, Order> activeOrders` | ConcurrentHashMap — orderId → Order |
| `List<RestaurantObserver> observers` | CopyOnWriteArrayList — waiters + other observers |
| `BlockingQueue<OrderItem> kitchenQueue` | LinkedBlockingQueue — items waiting to be prepared |
| `ExecutorService kitchen` | FixedThreadPool of chefs |
| `cookLoop(chef)` | take() from kitchenQueue → chef.prepareItem() → notifyObservers(ORDER_READY) |
| `getAvailableTables(partySize)` | Filter AVAILABLE + capacity >= partySize |
| `reserveTable(customer, tableId, dateTime)` | synchronized — set RESERVED, create reservation |
| `cancelReservation(resId)` | Remove from map → table AVAILABLE |
| `seatReservation(resId, waiter)` | Table OCCUPIED + assign waiter |
| `seatWalkIn(tableId, waiter)` | Table OCCUPIED + assign waiter |
| `createOrder(tableId)` | Validate OCCUPIED → create empty order |
| `submitToKitchen(orderId)` | Offer all items to kitchenQueue |
| `generateBill(orderId, taxRate, serviceCharge)` | Validate all served → BaseBill + Tax + Service decorators |
| `processPayment(orderId, payment, bill)` | Pay → free table on success |

### Menu

| Field/Method | Description |
|---|---|
| `Map<String, MenuItem> items` | Flat map — itemId → MenuItem |
| `addItem(MenuItem)` | Add to menu |
| `getItem(itemId)` | Look up by id |

### MenuItem

| Field/Method | Description |
|---|---|
| `String id` | Item identifier |
| `String name` | e.g., "Paneer Tikka" |
| `double price` | Unit price |

### Table

| Field/Method | Description |
|---|---|
| `String id` | Table identifier |
| `int capacity` | Max seats |
| `SeatingArrangement arrangement` | INDOOR, OUTDOOR, PRIVATE, BAR |
| `volatile TableStatus status` | AVAILABLE, OCCUPIED, RESERVED |
| `Waiter assignedWaiter` | Currently serving waiter |
| `assignWaiter(waiter)` | Set assigned waiter |

### Customer

| Field/Method | Description |
|---|---|
| `String id` | Customer id |
| `String name` | Name |
| `String phone` | Phone |

### Reservation

| Field/Method | Description |
|---|---|
| `String id` | UUID |
| `Customer customer` | Who reserved |
| `Table table` | Which table |
| `LocalDateTime dateTime` | When |
| `ReservationStatus status` | CONFIRMED, CANCELLED |

### OrderItem (per-item state machine)

| Field/Method | Description |
|---|---|
| `MenuItem menuItem` | Which menu item |
| `int quantity` | How many |
| `OrderItemStatus status` | ORDERED → PREPARING → READY_FOR_PICKUP → SERVED |
| `nextState()` | Transition to next valid state, throw if already SERVED |
| `getSubtotal()` | price × quantity |

### Order (flat — no meals)

| Field/Method | Description |
|---|---|
| `String id` | UUID |
| `Table table` | Which table |
| `List<OrderItem> items` | All items in this order |
| `addItem(OrderItem)` | Add an item |
| `isFullyServed()` | All items SERVED? |
| `getTotal()` | Sum of all item subtotals |

---

## 6. Staff

### Staff (abstract)
`String id`, `String name`

### Chef extends Staff

| Method | Description |
|---|---|
| `prepareItem(OrderItem)` | ORDERED → PREPARING → (simulate cook) → READY_FOR_PICKUP |

Chef runs in a `cookLoop` inside Branch. Blocks on `kitchenQueue.take()`, prepares item, Branch fires observer.

### Waiter extends Staff implements RestaurantObserver

| Field/Method | Description |
|---|---|
| `ExecutorService serveLoop` | SingleThreadExecutor — internal queue handles FIFO |
| `onEvent(data)` | On ORDER_READY → `serveLoop.submit(() → item.nextState())` |
| `shutdown()` | `serveLoop.shutdown()` |

No explicit BlockingQueue needed — `Executors.newSingleThreadExecutor()` has an internal LinkedBlockingQueue.
Each submitted task is a serve operation. Tasks execute in submission order (FIFO).

---

## 7. Billing (Decorator Pattern)

```
BillComponent (interface)
├── calculateTotal() → double
├── getDescription() → String
│
├── BaseBill              — order.getTotal()
├── TaxDecorator          — wrapped.total × (1 + rate%)
└── ServiceChargeDecorator — wrapped.total + flat charge

Usage:
  BillComponent bill = new BaseBill(order);
  bill = new TaxDecorator(bill, 5.0);           // 5% tax
  bill = new ServiceChargeDecorator(bill, 50.0); // ₹50 service
  bill.calculateTotal();  // stacked
  bill.getDescription();  // "Base Bill + Tax(5.0%) + Service(₹50.0)"
```

Stackable — add new decorators (discount, packaging fee) without modifying existing ones.

---

## 8. Payment (Strategy Pattern)

```
PaymentModeStrategy (interface)
├── pay(amount) → PaymentResult
│
├── CashPayment    — prints receipt, returns success
├── CardPayment    — charges card, returns success
```

PaymentResult holds `boolean success` and `String message`.

---

## 9. Observer

```
RestaurantObserver (interface)
├── onEvent(RestaurantEventData data)

RestaurantEventData
├── RestaurantEvent event     — ORDER_READY, PAYMENT_COMPLETED
├── String message            — description
├── OrderItem readyItem       — the item that's ready (nullable)

Who fires:
├── Branch.cookLoop() → notifyObservers(ORDER_READY, item) after chef prepares

Who listens:
├── Waiter → onEvent → serveLoop.submit(serve task)
├── Any other observer (SMS, display board, etc.)

Branch (as subject):
├── CopyOnWriteArrayList<RestaurantObserver> observers
├── subscribe(observer)
├── unsubscribe(observer)
├── notifyObservers(data) — called from cookLoop and processPayment
```

---

## 10. Interaction Flows

### Reserve Table
```
1. getAvailableTables(partySize) → filter AVAILABLE + capacity
2. reserveTable(customer, tableId, dateTime) → synchronized → set RESERVED → store reservation
```

### Cancel Reservation
```
1. reservations.remove(resId) → set CANCELLED → table AVAILABLE
```

### Seat (Walk-in or Reservation)
```
1. Set table OCCUPIED
2. Assign waiter to table
```

### Create Order + Submit to Kitchen
```
1. createOrder(tableId) → validate OCCUPIED → create empty Order
2. order.addItem(new OrderItem(menuItem, qty)) — each starts at ORDERED
3. submitToKitchen(orderId) → offer all items to kitchenQueue
```

### Kitchen → Auto Prepare → Auto Serve (async)
```
4. Chef thread: kitchenQueue.take() → chef.prepareItem()
   - ORDERED → PREPARING → (cook) → READY_FOR_PICKUP
5. Branch calls notifyObservers(ORDER_READY, item)
6. Waiter.onEvent() → serveLoop.submit(() → item.nextState())
   - READY_FOR_PICKUP → SERVED
   - Executes in FIFO order on waiter's single thread
```

### Generate Bill + Pay
```
7. Validate order.isFullyServed()
8. BaseBill → TaxDecorator → ServiceChargeDecorator
9. paymentMode.pay(bill.calculateTotal())
10. If success → table AVAILABLE, clear waiter, remove order
```

### Full Flow Diagram
```
Waiter creates order → addItems → submitToKitchen
                                       ↓
                              kitchenQueue.offer(items)
                                       ↓
                              Chef: take() + prepareItem()
                              ORDERED → PREPARING → READY_FOR_PICKUP
                                       ↓
                              notifyObservers(ORDER_READY, item)
                                       ↓
                              Waiter.onEvent() → serveLoop.submit()
                                       ↓
                              Executor internal queue → nextState() → SERVED
                                       ↓
                              order.isFullyServed() → generateBill → pay
```

---

## 11. PlantUML Class Diagram

```plantuml
@startuml
skinparam classAttributeIconSize 0

class Restaurant {
    - name : String
    - branches : Map<String, Branch>
}

class Branch {
    - id : String
    - address : String
    - menu : Menu
    - tables : ConcurrentHashMap
    - reservations : ConcurrentHashMap
    - activeOrders : ConcurrentHashMap
    - observers : CopyOnWriteArrayList
    - kitchenQueue : BlockingQueue<OrderItem>
    - kitchen : ExecutorService
    + reserveTable(customer, tableId, dateTime)
    + cancelReservation(resId)
    + seatReservation(resId, waiter)
    + seatWalkIn(tableId, waiter)
    + createOrder(tableId)
    + submitToKitchen(orderId)
    + generateBill(orderId, tax, service)
    + processPayment(orderId, payment, bill)
    - cookLoop(chef)
    - notifyObservers(data)
}

class Menu {
    - items : Map<String, MenuItem>
}

class MenuItem {
    - id : String
    - name : String
    - price : double
}

class Table {
    - id : String
    - capacity : int
    - arrangement : SeatingArrangement
    - status : TableStatus
    - assignedWaiter : Waiter
}

class Customer {
    - id : String
    - name : String
    - phone : String
}

class Reservation {
    - id : String
    - customer : Customer
    - table : Table
    - dateTime : LocalDateTime
    - status : ReservationStatus
}

class Order {
    - id : String
    - table : Table
    - items : List<OrderItem>
    + isFullyServed() : boolean
    + getTotal() : double
}

class OrderItem {
    - menuItem : MenuItem
    - quantity : int
    - status : OrderItemStatus
    + nextState()
    + getSubtotal() : double
}

abstract class Staff {
    - id : String
    - name : String
}

class Chef extends Staff {
    + prepareItem(OrderItem)
}

class Waiter extends Staff implements RestaurantObserver {
    - serveLoop : ExecutorService
    + onEvent(data)
    + shutdown()
}

interface RestaurantObserver {
    + onEvent(RestaurantEventData)
}

class RestaurantEventData {
    - event : RestaurantEvent
    - message : String
    - readyItem : OrderItem
}

enum RestaurantEvent { ORDER_READY, PAYMENT_COMPLETED }
enum OrderItemStatus { ORDERED, PREPARING, READY_FOR_PICKUP, SERVED }
enum TableStatus { AVAILABLE, OCCUPIED, RESERVED }
enum SeatingArrangement { INDOOR, OUTDOOR, PRIVATE, BAR }
enum ReservationStatus { CONFIRMED, CANCELLED }

interface BillComponent {
    + calculateTotal() : double
    + getDescription() : String
}
class BaseBill implements BillComponent
class TaxDecorator implements BillComponent
class ServiceChargeDecorator implements BillComponent

interface PaymentModeStrategy {
    + pay(amount) : PaymentResult
}
class CashPayment implements PaymentModeStrategy
class CardPayment implements PaymentModeStrategy

class PaymentResult {
    - success : boolean
    - message : String
}

Restaurant --> Branch : has
Branch --> Menu : has
Branch --> Table : manages
Branch --> Reservation : manages
Branch --> Order : manages
Branch --> RestaurantObserver : notifies
Menu --> MenuItem : contains
Order --> OrderItem : contains
OrderItem --> MenuItem : references
Table --> Waiter : assigned
Reservation --> Customer : for
Reservation --> Table : on
Waiter ..|> RestaurantObserver : implements
TaxDecorator --> BillComponent : wraps
ServiceChargeDecorator --> BillComponent : wraps

@enduml
```

---

## 12. Design Patterns

| Pattern | Where | Why |
|---------|-------|-----|
| **Observer** | Branch → Waiter (ORDER_READY) | Chef notifies waiter via observer, no polling needed |
| **Producer-Consumer** | Kitchen queue (chefs consume), Waiter executor (serve tasks) | Async, decoupled, non-blocking |
| **Decorator** | Bill = BaseBill + Tax + ServiceCharge | Stackable charges without modifying Order |
| **Strategy** | PaymentModeStrategy (card, cash) | Pluggable payment modes |
| **State Machine (enum)** | OrderItem: ORDERED → PREPARING → READY → SERVED | Per-item tracking via nextState() |

---

## 13. Concurrency

| Component | Mechanism | Why |
|---|---|---|
| `kitchenQueue` | LinkedBlockingQueue | Chefs block on take(), no busy waiting |
| `kitchen` | Executors.newFixedThreadPool(numChefs) | Multiple chefs work in parallel |
| `Waiter.serveLoop` | Executors.newSingleThreadExecutor() | FIFO serve via internal queue |
| tables, reservations, activeOrders | ConcurrentHashMap | Thread-safe reads/writes |
| observers | CopyOnWriteArrayList | Safe iteration during notification |
| Table.status | volatile | Visibility across threads |
| reserveTable | synchronized | Prevent double reservation on same table |

### Why no separate KitchenService class?
Branch owns the kitchen queue and cook threads directly. No callback (`Consumer<>`) needed —
Branch calls `notifyObservers()` directly in `cookLoop()`. Simpler, fewer classes. If interviewer
asks about SRP, mention it can be extracted in production.

### Why no BlockingQueue in Waiter?
`Executors.newSingleThreadExecutor()` already has an internal `LinkedBlockingQueue`.
Submitting a task is the same as offer + take. No need for a separate queue + while(true) loop.

### Flow across queues
```
kitchenQueue.offer(item)  →  Chef: take() + prepare  →  notifyObservers(ORDER_READY)
                                                              ↓
                                                    Waiter.onEvent → serveLoop.submit()
                                                              ↓
                                                    Executor internal queue → SERVED
```

---

## 14. Quick Reference — Interview Flow

```
1. State problem → "Multi-branch restaurant with menu, tables, orders, reservations"
2. Entities → Restaurant, Branch, Menu, Table, Order, OrderItem, Customer, Reservation
3. Table → AVAILABLE/OCCUPIED/RESERVED, walk-in vs reservation, waiter assignment
4. Order → create → add items → submit to kitchen
5. Kitchen → BlockingQueue in Branch, chef thread pool, prepareItem with per-item state
6. Waiter → observer, onEvent → executor.submit(serve task), FIFO via internal queue
7. Bill → Decorator: BaseBill + Tax + ServiceCharge
8. Payment → Strategy: card, cash
9. Reservation → reserve (synchronized), cancel (remove from map), seat with waiter
10. Concurrency → BlockingQueue, ConcurrentHashMap, synchronized, volatile, executor internal queue
```

---

## 15. Comparison with Previous Systems

| Concept | Parking Lot | Library | Inventory | Shopping Cart | Restaurant |
|---------|-------------|---------|-----------|---------------|------------|
| Resource | ParkingSpot | Book copies | StockEntry | Product stock | Table |
| Receipt | Ticket | BorrowSlip | StockMovement | CartItem | Order |
| State machine | N/A | N/A | N/A | N/A | OrderItem (per-item) |
| Queue-based async | N/A | N/A | N/A | N/A | Kitchen queue + Waiter executor |
| Strategy | Pricing, Payment | Fine, Payment | Replenishment | Discount, Coupon | Payment |
| Observer | Dashboard | Notifications | Alerts | N/A | Kitchen → Waiter |
| Decorator | N/A | N/A | N/A | N/A | Bill (Tax + Service) |
| New concepts | CAS on spot | Two-phase CAS | Ordered locking | Coupon exclusivity | Producer-consumer, per-item state, bill decorator, staff hierarchy |

### Project Structure
```
_5_ResturantManagementSystem_V1/
├── entities/
│   ├── Branch.java         (kitchen queue + cook loop inline, all operations)
│   ├── Restaurant.java
│   ├── Table.java
│   ├── Menu.java
│   ├── MenuItem.java
│   ├── Order.java          (flat — List<OrderItem>)
│   ├── OrderItem.java      (per-item state machine)
│   ├── Customer.java
│   └── Reservation.java
├── staff/
│   ├── Staff.java          (abstract)
│   ├── Chef.java           (prepareItem)
│   └── Waiter.java         (observer + SingleThreadExecutor)
├── observer/
│   ├── RestaurantObserver.java
│   └── RestaurantEventData.java
├── billing/
│   ├── BillComponent.java  (interface)
│   ├── BaseBill.java
│   ├── TaxDecorator.java
│   └── ServiceChargeDecorator.java
├── payment/
│   ├── PaymentModeStrategy.java
│   ├── PaymentResult.java
│   ├── CashPayment.java
│   └── CardPayment.java
├── enums/
│   ├── OrderItemStatus.java
│   ├── TableStatus.java
│   ├── SeatingArrangement.java
│   ├── ReservationStatus.java
│   └── RestaurantEvent.java
├── Main.java
└── RestaurantManagementSystem_Design.md
```
