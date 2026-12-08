# Food Delivery System — LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Domain Notes](#2-domain-notes)
- [3. Requirements](#3-requirements)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Matching](#6-matching)
- [7. Observer](#7-observer)
- [8. Payment](#8-payment)
- [9. Interaction Flows](#9-interaction-flows)
- [10. Design Patterns](#10-design-patterns)
- [11. Concurrency](#11-concurrency)
- [12. Quick Reference — Interview Flow](#12-quick-reference--interview-flow)
- [13. Comparison with Ride Hailing](#13-comparison-with-ride-hailing)

---

## 1. Problem Statement

Design an online food delivery system (Swiggy/Zomato) where customers order food from restaurants, restaurants prepare and accept/reject orders, and delivery partners pick up and deliver the food — with state tracking, notifications, payment, and rating.

---

## 2. Domain Notes

```
Three actors in the chain: Customer → Restaurant → DeliveryPartner.
  (vs Ride Hailing which has two: Rider → Driver)

A Customer has an address and orders items from a restaurant's menu.
A Restaurant has a Menu (flat list of MenuItems), location, and status (OPEN/CLOSED).
  Restaurant can accept or reject an order.
A DeliveryPartner has a volatile location and status (AVAILABLE/ON_DELIVERY/OFFLINE).
  Same tryAssign() atomic gate pattern as Ride Hailing Driver.
  Partner is NOT assigned at order placement — assigned when food is READY_FOR_PICKUP.

An Order has a 10-state machine (3 phases):
  Phase 1 — Customer → Restaurant:
    PLACED → ACCEPTED (restaurant accepts) or CANCELLED (restaurant rejects)
  Phase 2 — Restaurant prepares:
    ACCEPTED → PREPARING → READY_FOR_PICKUP
  Phase 3 — Partner delivers:
    READY_FOR_PICKUP → PARTNER_ASSIGNED → PICKED_UP → EN_ROUTE → DELIVERED → PAID

Partner assignment happens automatically when restaurant marks order READY_FOR_PICKUP.
  MatchingStrategy finds nearest available partner near the restaurant.
  partner.tryAssign() — synchronized(lock): AVAILABLE → ON_DELIVERY.

Pricing: itemTotal (sum of menu item prices × quantities) + deliveryFee (distance × rate).
Payment: PaymentModeStrategy — UPI, COD.
Rating: one-way — customer rates restaurant (food quality) + partner (delivery).
Observer: customer notified at every state transition via DeliveryObserver.

Order.transition() is synchronized to prevent race conditions
  (two threads transitioning the same order simultaneously).
  Alternative: AtomicReference<OrderStatus> with CAS for lock-free transitions.
```

---

## 3. Requirements

### Functional
1. Customer places order from a restaurant's menu
2. Restaurant accepts or rejects the order
3. Restaurant prepares food, marks ready
4. System auto-assigns nearest delivery partner when food is ready
5. Partner picks up, delivers to customer
6. Payment via UPI or COD
7. Customer rates restaurant and partner
8. Cancel order before pickup
9. Reject order if restaurant is closed

### Non-Functional
1. Thread-safe: concurrent orders don't double-assign a partner
2. DeliveryPartner.tryAssign() is the atomic gate
3. Order.transition() is synchronized — prevents race on state changes
4. Observer notifications don't block the main flow
5. Extensible: new matching strategies, payment modes, notification channels

---

## 4. Core Entities (Top-Down)

```
FoodDeliverySystem (orchestrator)
  ├── Map<String, Customer> customers
  ├── Map<String, Restaurant> restaurants
  ├── Map<String, DeliveryPartner> partners
  ├── Map<String, Order> activeOrders
  ├── List<Order> orderHistory
  ├── MatchingStrategy
  ├── List<DeliveryObserver> observers
  │
  ├── Customer (id, name, phone, address, location)
  ├── Restaurant (id, name, location, menu, status, rating)
  │     └── Menu → List<MenuItem> (id, name, price)
  ├── DeliveryPartner (id, name, phone, volatile location, status, rating, lock)
  ├── Order (id, customer, restaurant, items, partner, volatile status, fares, timestamps, ratings)
  │     └── OrderItem (menuItem, quantity)
  └── Location (lat, lng — immutable value object)
```

---

## 5. Entity Details

### FoodDeliverySystem

| Field/Method | Description |
|---|---|
| `placeOrder(customerId, restaurantId, items) → Order` | Validate restaurant OPEN → calculate fees → create Order(PLACED) |
| `acceptOrder(orderId)` | PLACED → ACCEPTED |
| `rejectOrder(orderId)` | PLACED → CANCELLED |
| `startPreparing(orderId)` | ACCEPTED → PREPARING |
| `markReady(orderId)` | PREPARING → READY_FOR_PICKUP → auto-assign partner |
| `pickUpOrder(orderId)` | PARTNER_ASSIGNED → PICKED_UP |
| `markEnRoute(orderId)` | PICKED_UP → EN_ROUTE |
| `deliverOrder(orderId)` | EN_ROUTE → DELIVERED |
| `processPayment(orderId, paymentMode)` | DELIVERED → PAID, release partner |
| `cancelOrder(orderId)` | Cancel if before PICKED_UP |
| `rateOrder(orderId, restaurantScore, partnerScore)` | One-way rating |

### Customer

| Field/Method | Description |
|---|---|
| `String id, name, phone, address` | Identity + delivery address |
| `Location location` | For delivery fee calculation |

### Restaurant

| Field/Method | Description |
|---|---|
| `String id, name` | Identity |
| `Location location` | For distance (delivery fee + partner matching) |
| `Menu menu` | Flat list of MenuItems |
| `RestaurantStatus status` | OPEN, CLOSED |
| `addRating(score)` | synchronized(lock) |

### DeliveryPartner

| Field/Method | Description |
|---|---|
| `volatile Location location` | Read by matching, written by partner |
| `PartnerStatus status` | Guarded by synchronized(lock) |
| `tryAssign() → boolean` | synchronized: AVAILABLE → ON_DELIVERY, atomic gate |
| `release()` | synchronized: ON_DELIVERY → AVAILABLE |
| `addRating(score)` | synchronized(lock) |

### Order (10-state machine)

| Field/Method | Description |
|---|---|
| `volatile OrderStatus status` | Full state machine |
| `double itemTotal` | Sum of item prices × quantities |
| `double deliveryFee` | distance(restaurant, customer) × rate |
| `double totalFare` | itemTotal + deliveryFee |
| `transition(expected, next)` | synchronized — atomic check + set |
| `DeliveryPartner partner` | Set when food is READY (not at placement) |

### OrderItem

| Field/Method | Description |
|---|---|
| `MenuItem menuItem` | What |
| `int quantity` | How many |
| `getSubtotal()` | price × quantity |

---

## 6. Matching

```
MatchingStrategy (interface)
├── DeliveryPartner findPartner(List<DeliveryPartner> available, Location restaurantLocation)
│
├── NearestFirstStrategy — closest AVAILABLE partner to the restaurant
```

Partner is matched when food is READY_FOR_PICKUP (not at order placement).
This avoids assigning a partner who waits 20 minutes while food is being prepared.

```java
// In markReady():
order.transition(PREPARING, READY_FOR_PICKUP);
assignPartner(orderId); // auto-triggered

// assignPartner():
DeliveryPartner matched = matchingStrategy.findPartner(partners, restaurant.location);
if (matched == null) → CANCELLED (no partners available)
if (!matched.tryAssign()) → CANCELLED (partner became unavailable)
order.setPartner(matched);
order.transition(READY_FOR_PICKUP, PARTNER_ASSIGNED);
```

---

## 7. Observer

```
DeliveryObserver (interface)
├── onEvent(DeliveryNotification)

DeliveryNotification
├── DeliveryEvent event
├── String orderId
├── String message

DeliveryEvent (enum)
├── ORDER_PLACED, ORDER_ACCEPTED, ORDER_PREPARING, ORDER_READY
├── PARTNER_ASSIGNED, ORDER_PICKED_UP, ORDER_EN_ROUTE
├── ORDER_DELIVERED, ORDER_PAID, ORDER_CANCELLED

Concrete:
├── SMSDeliveryObserver — prints SMS at every transition

FoodDeliverySystem (as subject):
├── CopyOnWriteArrayList<DeliveryObserver> observers
├── notify(event, orderId, message) — called at every state change
```

---

## 8. Payment

```
PaymentModeStrategy (interface)
├── pay(amount) → PaymentResult
│
├── UPIPayment
├── CODPayment
```

Payment happens after DELIVERED. On success → PAID → partner.release() → order to history.

---

## 9. Interaction Flows

### Phase 1: Customer → Restaurant

```
1. placeOrder(customerId, restaurantId, items):
   a. Validate customer, restaurant exists, restaurant OPEN
   b. Calculate itemTotal = sum of item subtotals
   c. Calculate deliveryFee = distance(restaurant, customer) × ₹5/km
   d. Create Order(PLACED), totalFare = itemTotal + deliveryFee
   e. notify(ORDER_PLACED)

2. Restaurant decides:
   acceptOrder(orderId): PLACED → ACCEPTED → notify(ORDER_ACCEPTED)
   rejectOrder(orderId): PLACED → CANCELLED → notify(ORDER_CANCELLED)
```

### Phase 2: Restaurant Prepares

```
3. startPreparing(orderId): ACCEPTED → PREPARING → notify(ORDER_PREPARING)

4. markReady(orderId): PREPARING → READY_FOR_PICKUP → notify(ORDER_READY)
   → auto-trigger: assignPartner(orderId)
     a. Find nearest AVAILABLE partner near restaurant
     b. partner.tryAssign() — atomic gate
     c. READY_FOR_PICKUP → PARTNER_ASSIGNED
     d. notify(PARTNER_ASSIGNED)
```

### Phase 3: Partner Delivers

```
5. pickUpOrder(orderId):  PARTNER_ASSIGNED → PICKED_UP → notify
6. markEnRoute(orderId):  PICKED_UP → EN_ROUTE → notify
7. deliverOrder(orderId): EN_ROUTE → DELIVERED → notify

8. processPayment(orderId, UPI/COD):
   — DELIVERED → PAID
   — partner.release() → AVAILABLE
   — Move to orderHistory
   — notify(ORDER_PAID)

9. rateOrder(orderId, restaurantScore, partnerScore):
   — Customer rates restaurant + partner (one-way)
   — synchronized(lock) on each
```

### Cancel

```
cancelOrder(orderId):
  — Only from PLACED / ACCEPTED / PREPARING / READY_FOR_PICKUP / PARTNER_ASSIGNED
  — If partner assigned → partner.release()
  — CANCELLED → notify
```

### Sequence Diagram

```
Customer        FoodDeliverySystem      Restaurant        Partner
  │                    │                    │                │
  │ placeOrder()       │                    │                │
  │───────────────────>│                    │                │
  │ Order(PLACED)      │                    │                │
  │<───────────────────│                    │                │
  │                    │                    │                │
  │                    │ acceptOrder()      │                │
  │                    │<───────────────────│                │
  │ ORDER_ACCEPTED     │                    │                │
  │<───────────────────│                    │                │
  │                    │                    │                │
  │                    │ startPreparing()   │                │
  │                    │<───────────────────│                │
  │                    │ markReady()        │                │
  │                    │<───────────────────│                │
  │                    │                    │                │
  │                    │ assignPartner()    │                │
  │                    │ tryAssign() ✓      │                │
  │                    │───────────────────────────────────>│
  │ PARTNER_ASSIGNED   │                    │                │
  │<───────────────────│                    │                │
  │                    │                    │                │
  │                    │ pickUpOrder()      │                │
  │                    │<──────────────────────────────────-│
  │                    │ markEnRoute()      │                │
  │                    │<──────────────────────────────────-│
  │                    │ deliverOrder()     │                │
  │                    │<──────────────────────────────────-│
  │ ORDER_DELIVERED    │                    │                │
  │<───────────────────│                    │                │
  │                    │                    │                │
  │ processPayment()   │                    │                │
  │───────────────────>│                    │                │
  │                    │ partner.release()  │                │
  │ ORDER_PAID         │                    │                │
  │<───────────────────│                    │                │
```

---

## 10. Design Patterns

| Pattern | Where | Why |
|---------|-------|-----|
| **Strategy** | MatchingStrategy (nearest partner) | Pluggable partner assignment |
| **Strategy** | PaymentModeStrategy (UPI, COD) | Pluggable payment modes |
| **Observer** | DeliveryObserver — customer notified at every transition | Decouple notification from order flow |
| **State Machine** | OrderStatus with synchronized transition — 10 states | Order lifecycle with validated transitions |
| **Value Object** | Location (immutable) | Distance calculation |

---

## 11. Concurrency

| Component | Mechanism | Why |
|---|---|---|
| `DeliveryPartner.tryAssign()` | `synchronized(lock)` | Atomic gate — one order per partner |
| `DeliveryPartner.release()` | `synchronized(lock)` | Safe status change |
| `DeliveryPartner.status` | Guarded by lock | All access via synchronized methods |
| `DeliveryPartner.location` | `volatile` | Read by matching, written by partner |
| `DeliveryPartner.rating` | `synchronized(lock)` | Atomic read-modify-write |
| `Restaurant.rating` | `synchronized(lock)` | Atomic read-modify-write |
| `Order.status` | `volatile` | Read externally without lock |
| `Order.transition()` | `synchronized(this)` | Atomic check-and-set on status |
| All maps | ConcurrentHashMap | Thread-safe |
| History, observers | CopyOnWriteArrayList | Safe iteration |

### Why synchronized on Order.transition()?
Two threads calling acceptOrder() and cancelOrder() on the same order simultaneously:
without synchronization, both see PLACED, both pass the check, last write wins.
synchronized ensures only one thread transitions at a time.

### Alternative: AtomicReference CAS (commented in code)
```java
// private final AtomicReference<OrderStatus> statusRef = new AtomicReference<>(OrderStatus.PLACED);
// public boolean transition(OrderStatus expected, OrderStatus next) {
//     return statusRef.compareAndSet(expected, next);
// }
```
Lock-free, fails fast — caller checks boolean return.

---

## 12. Quick Reference — Interview Flow

```
1. "Food delivery: customer orders, restaurant prepares, partner delivers"
2. Three actors: Customer → Restaurant → DeliveryPartner
3. State machine: PLACED → ACCEPTED → PREPARING → READY → PARTNER_ASSIGNED → PICKED_UP → EN_ROUTE → DELIVERED → PAID
4. Restaurant accepts/rejects order
5. Partner matched when food is READY (not at order placement)
6. tryAssign() atomic gate on partner
7. Pricing: item total + delivery fee (distance-based)
8. Rating: one-way — customer rates restaurant + partner
9. Observer: customer notified at every transition
10. synchronized on Order.transition() — prevents race on state changes
11. "This is ride hailing with a restaurant in the middle and a catalog"
```

---

## PlantUML Class Diagram

```plantuml
@startuml
skinparam classAttributeIconSize 0

class FoodDeliverySystem {
    - customers : ConcurrentHashMap
    - restaurants : ConcurrentHashMap
    - partners : ConcurrentHashMap
    - activeOrders : ConcurrentHashMap
    + placeOrder(customerId, restaurantId, items) : Order
    + acceptOrder(orderId)
    + rejectOrder(orderId)
    + startPreparing(orderId)
    + markReady(orderId)
    + pickUpOrder(orderId)
    + deliverOrder(orderId)
    + processPayment(orderId, paymentMode)
    + cancelOrder(orderId)
    + rateOrder(orderId, restScore, partnerScore)
}

class Customer {
    - id : String
    - name : String
    - address : String
    - location : Location
}

class Restaurant {
    - id : String
    - name : String
    - location : Location
    - menu : Menu
    - status : RestaurantStatus
}

class Menu {
    - items : Map<String, MenuItem>
}

class MenuItem {
    - id : String
    - name : String
    - price : double
}

class DeliveryPartner {
    - id : String
    - location : volatile Location
    - status : PartnerStatus
    - lock : Object
    + tryAssign() : boolean
    + release()
}

class Order {
    - id : String
    - customer : Customer
    - restaurant : Restaurant
    - items : List<OrderItem>
    - partner : DeliveryPartner
    - status : volatile OrderStatus
    - totalFare : double
    + transition(expected, next)
}

class OrderItem {
    - menuItem : MenuItem
    - quantity : int
    + getSubtotal() : double
}

class Location {
    - lat : double
    - lng : double
    + distanceTo(Location) : double
}

interface MatchingStrategy {
    + findPartner(available, location) : DeliveryPartner
}
class NearestFirstStrategy implements MatchingStrategy

interface PaymentModeStrategy {
    + pay(amount) : PaymentResult
}

interface DeliveryObserver {
    + onEvent(DeliveryNotification)
}
class SMSDeliveryObserver implements DeliveryObserver

enum OrderStatus {
    PLACED
    ACCEPTED
    PREPARING
    READY_FOR_PICKUP
    PARTNER_ASSIGNED
    PICKED_UP
    EN_ROUTE
    DELIVERED
    PAID
    CANCELLED
}

FoodDeliverySystem --> Customer : manages
FoodDeliverySystem --> Restaurant : manages
FoodDeliverySystem --> DeliveryPartner : manages
FoodDeliverySystem --> Order : tracks
FoodDeliverySystem --> DeliveryObserver : notifies
Restaurant --> Menu : has
Menu --> MenuItem : contains
Order --> OrderItem : contains
Order --> Customer : for
Order --> Restaurant : from
Order --> DeliveryPartner : delivered by

@enduml
```

---

## 13. Comparison with Ride Hailing


| Aspect | Ride Hailing | Food Delivery |
|--------|-------------|---------------|
| Actors | 2 (Rider, Driver) | 3 (Customer, Restaurant, Partner) |
| Matching when? | At ride request | At food ready |
| State machine | 7 states | 10 states (+restaurant prep) |
| Provider accepts | Driver accepts ride | Restaurant accepts order |
| What's delivered | Person | Food |
| Catalog | N/A | Restaurant menu |
| Pricing | Base + perKm + perMin (surge) | Item total + delivery fee |
| Rating | Two-way | One-way |
| Atomic gate | Driver.tryAssign() | DeliveryPartner.tryAssign() |
| transition() safety | volatile only | synchronized (or CAS) |
| Prep phase | N/A | ACCEPTED → PREPARING → READY |
| Partner assigned | At request (or fan-out) | At READY_FOR_PICKUP |

### Project Structure
```
_9_FoodDelivery/
├── entities/
│   ├── FoodDeliverySystem.java  (3-phase orchestrator)
│   ├── Order.java               (10-state machine, synchronized transition)
│   ├── Customer.java
│   ├── Restaurant.java          (menu, status, rating)
│   ├── DeliveryPartner.java     (tryAssign, volatile location)
│   ├── Menu.java, MenuItem.java
│   ├── OrderItem.java
│   └── Location.java
├── matching/
│   ├── MatchingStrategy.java
│   └── NearestFirstStrategy.java
├── observer/
│   ├── DeliveryObserver.java
│   ├── DeliveryNotification.java
│   └── SMSDeliveryObserver.java
├── payment/
│   ├── PaymentModeStrategy.java
│   ├── PaymentResult.java
│   ├── UPIPayment.java
│   └── CODPayment.java
├── enums/
│   ├── OrderStatus.java (10 states)
│   ├── RestaurantStatus.java
│   ├── PartnerStatus.java
│   └── DeliveryEvent.java
├── Main.java
└── FoodDelivery_Design.md
```
