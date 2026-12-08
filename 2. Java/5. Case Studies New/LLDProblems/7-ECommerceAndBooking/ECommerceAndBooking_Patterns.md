# E-Commerce & Booking -- Interview Revision Notes

Quick-reference patterns, approaches, and concurrency techniques extracted from:
Amazon, RideHailing (V1/V2), FoodDelivery, MeetingScheduler, GoogleCalendar, OnlineAuction, ShoppingCart.

---

## Table of Contents

- [1. Booking/Reservation -- The Atomic Claim Pattern](#1-bookingreservation----the-atomic-claim-pattern)
- [2. State Machines -- Order/Ride Lifecycles](#2-state-machines----orderride-lifecycles)
- [3. Matching/Dispatch -- Finding the Right Resource](#3-matchingdispatch----finding-the-right-resource)
- [4. Pricing Strategies](#4-pricing-strategies)
- [5. Time-Overlap Detection (TimeSlot.overlaps)](#5-time-overlap-detection-timeslotoverlaps)
- [6. Multi-Item Reservation with Rollback](#6-multi-item-reservation-with-rollback)
- [7. Discount Strategies (Shopping Cart)](#7-discount-strategies-shopping-cart)
- [8. TTL-Based Estimates and Coupons](#8-ttl-based-estimates-and-coupons)
- [9. Composite Filter -- Extensible Search](#9-composite-filter----extensible-search)
- [10. Builder Pattern -- Fluent Request Construction](#10-builder-pattern----fluent-request-construction)
- [11. Surge Pricing -- Decorator on Strategy](#11-surge-pricing----decorator-on-strategy)
- [12. Fan-Out Accept Race (Ride Hailing V2)](#12-fan-out-accept-race-ride-hailing-v2)
- [13. Observer -- Notification at Every Transition](#13-observer----notification-at-every-transition)
- [14. Concurrency Toolkit](#14-concurrency-toolkit)
- [15. Cross-Problem Pattern Matrix](#15-cross-problem-pattern-matrix)
- [16. Interview Approach (5-minute plan)](#16-interview-approach-5-minute-plan)

---

## 1. Booking/Reservation -- The Atomic Claim Pattern

The same problem repeats: check availability + claim must be atomic.

```java
// Room booking (MeetingScheduler, GoogleCalendar) -- synchronized with overlap check
public boolean book(Meeting meeting) {
    synchronized (lock) {
        for (Meeting m : meetings) {
            if (m.getTimeSlot().overlaps(meeting.getTimeSlot())) return false;
        }
        meetings.add(meeting);
        return true;
    }
}

// Driver/Partner assignment (RideHailing, FoodDelivery) -- synchronized atomic gate
public boolean tryAssign() {
    synchronized (lock) {
        if (status != AVAILABLE) return false;
        status = ON_RIDE;  // or ON_DELIVERY
        return true;
    }
}

// Stock reservation (Amazon) -- CAS loop, lock-free
public boolean reserveStock(int qty) {
    while (true) {
        int current = quantity.get();
        if (current < qty) return false;
        if (quantity.compareAndSet(current, current - qty)) return true;
    }
}

// Auction bid (OnlineAuction) -- synchronized compound check
public boolean placeBid(Bid bid) {
    synchronized (lock) {
        if (status != ACTIVE || isExpired()) return false;
        if (bid.getAmount() <= highestBid.getAmount()) return false;
        bids.add(bid);
        highestBid = bid;
        return true;
    }
}
```

**When to use what:**
- `synchronized`: compound operations (read + compare + update) -- bidding, overlap check
- CAS: simple integer decrement -- stock counts
- `AtomicBoolean`: one-shot assignment -- Ride V2

---

## 2. State Machines -- Order/Ride Lifecycles

```
Amazon:        PLACED -> CONFIRMED -> SHIPPED -> DELIVERED, CANCELLED
RideHailing:   REQUESTED -> MATCHED -> EN_ROUTE -> ARRIVED -> IN_PROGRESS -> COMPLETED -> PAID
FoodDelivery:  PLACED -> ACCEPTED -> PREPARING -> READY -> ASSIGNED -> PICKED_UP -> EN_ROUTE -> DELIVERED -> PAID
Auction:       ACTIVE -> SOLD / UNSOLD
```

All use `volatile` on status + `synchronized` transition:

```java
public void transition(OrderStatus expected, OrderStatus next) {
    synchronized (this) {
        if (status != expected) throw new RuntimeException("Invalid transition");
        status = next;
    }
}
```

---

## 3. Matching/Dispatch -- Finding the Right Resource

```java
// All follow the same pattern: filter eligible -> sort by distance -> pick best -> atomic claim
public interface MatchingStrategy {
    Driver findDriver(List<Driver> available, Location pickup, RideType type);
}

// NearestFirstStrategy (RideHailing, FoodDelivery)
public Driver findDriver(List<Driver> available, Location pickup, RideType type) {
    return available.stream()
        .filter(d -> d.getStatus() == AVAILABLE && d.getVehicle().getType() == type)
        .min(Comparator.comparingDouble(d -> d.getLocation().distanceTo(pickup)))
        .orElse(null);
}
```

**Key difference -- WHEN to match:**
- RideHailing: match when rider requests (immediate need)
- FoodDelivery: match when food is READY_FOR_PICKUP (avoids idle wait)
- Amazon: find nearest warehouse that can fulfill ALL items

---

## 4. Pricing Strategies

```
RideHailing:   baseFare + perKmRate x distance + perMinRate x minutes (per ride type)
FoodDelivery:  itemTotal + deliveryFee (distance x rate)
Amazon:        price locked at purchase time (OrderItem.priceAtPurchase)
ShoppingCart:  4 discount strategies wrapped by Coupon
Auction:       competitive bidding with reserve price
```

---

## 5. Time-Overlap Detection (TimeSlot.overlaps)

Used in MeetingScheduler, GoogleCalendar, Hotel (from ManagementSystems):

```java
public boolean overlaps(TimeSlot other) {
    // Two intervals overlap if max(start1, start2) < min(end1, end2)
    LocalDateTime overlapStart = start.isAfter(other.start) ? start : other.start;
    LocalDateTime overlapEnd = end.isBefore(other.end) ? end : other.end;
    return overlapStart.isBefore(overlapEnd);
}
// Back-to-back (9:00-10:00, 10:00-11:00) → NO overlap. start2 == end1 → not strictly before.
```

---

## 6. Multi-Item Reservation with Rollback

Amazon's stock reservation pattern:

```java
List<CartItem> reserved = new ArrayList<>();
try {
    for (CartItem item : cart.getItems()) {
        if (!warehouse.reserveStock(item.getProductId(), item.getQuantity())) {
            throw new RuntimeException("Insufficient stock for " + item.getProductId());
        }
        reserved.add(item);
    }
    // All reserved -- process payment
    PaymentResult result = paymentMode.pay(total);
    if (result.getStatus() == FAILED) throw new RuntimeException("Payment failed");
} catch (RuntimeException e) {
    // Rollback ALL reserved items
    for (CartItem item : reserved) {
        warehouse.releaseStock(item.getProductId(), item.getQuantity());
    }
    throw e;
}
```

Same pattern in MeetingScheduler (modify = cancel old + book new, re-add old if new fails).

---

## 7. Discount Strategies (Shopping Cart)

```java
public interface DiscountStrategy {
    double applyDiscount(double subtotal, List<CartItem> items);
}
// PercentageDiscount(10)         -> subtotal x 0.9
// FixedAmountDiscount(5000)      -> subtotal - 5000 (min 0)
// BuyXGetYDiscount("P2", 2, 1)  -> buy 2 get 1 free on specific product
// CategoryDiscount("Elec", 20)  -> 20% off all items in category

// Coupon wraps strategy + metadata (code, type, expiry, minCartValue)
// One coupon at a time -- applying new replaces existing
```

---

## 8. TTL-Based Estimates and Coupons

```java
// FareEstimate (RideHailing) -- 5-min TTL, one-time use
public boolean isExpired() { return now > createdAt.plus(ttl); }

// On requestRide: estimates.remove(estimateId) -- one-time-use gate
// If null -> "Estimate not found or already used"
// If expired -> "Estimate expired, please refresh"

// Coupon (ShoppingCart) -- expiry + min cart value
public boolean isValid(double subtotal) {
    return LocalDateTime.now().isBefore(expiry) && subtotal >= minCartValue;
}

// Auction auto-close -- ScheduledExecutorService
scheduler.schedule(() -> closeAuction(auctionId), duration, TimeUnit.MINUTES);
```

---

## 9. Composite Filter -- Extensible Search

```java
// MeetingScheduler -- chainable room filters
public class CompositeFilter implements RoomFilter {
    private final List<RoomFilter> filters = new ArrayList<>();
    public CompositeFilter add(RoomFilter f) { filters.add(f); return this; }
    public List<Room> filter(List<Room> rooms) {
        List<Room> result = rooms;
        for (RoomFilter f : filters) result = f.filter(result);
        return result;
    }
}
// Usage:
new CompositeFilter()
    .add(new AvailabilityFilter(timeSlot))
    .add(new CapacityFilter(4))
    .add(new FeatureFilter(Set.of(TV, WHITEBOARD)));

// Amazon -- stream-based filter chain (same approach, inline)
catalog.stream()
    .filter(p -> name == null || p.getName().toLowerCase().contains(name.toLowerCase()))
    .filter(p -> category == null || p.getCategory().equals(category))
    .filter(p -> minPrice == null || p.getPrice() >= minPrice)
    .collect(Collectors.toList());
```

---

## 10. Builder Pattern -- Fluent Request Construction

```java
// MeetingScheduler
Room room = new RoomBuilder("R1", "Huddle Room", 4)
    .withTV().withWhiteboard().build();

BookingRequest req = new BookingRequest.Builder("R1", start, end, "alice", participants)
    .withTV().withWhiteboard().build();
```

---

## 11. Surge Pricing -- Decorator on Strategy

```java
// RideHailing -- SurgePricing wraps StandardPricing
public class SurgePricing implements PricingStrategy {
    private final PricingStrategy base;
    private final double surgeMultiplier;
    public double calculateFare(Ride ride) {
        return base.calculateFare(ride) * surgeMultiplier;
    }
}
// Normal: StandardPricing. Peak hour: new SurgePricing(standard, 1.5)
```

---

## 12. Fan-Out Accept Race (Ride Hailing V2)

```
V1: match() returns 1 driver -> tryAssign() -> done
V2: findCandidates() returns top 5 -> notify all -> first to accept wins

Two CAS gates (no synchronized):
  Gate 1: driver.tryAssign() -- CAS: AVAILABLE -> ON_RIDE
  Gate 2: ride.tryAssign(driver) -- AtomicBoolean: false -> true
  
  If gate 1 passes but gate 2 fails -> driver.release() (rollback)
  First through BOTH gates wins. Losers notified via onRideTaken().
  
  30-second timeout via ScheduledExecutorService -- no accept -> CANCELLED.
```

---

## 13. Observer -- Notification at Every Transition

Same pattern across all problems -- CopyOnWriteArrayList, event data carrier, fire at every state change:

```
RideHailing:   RIDE_REQUESTED, DRIVER_MATCHED, EN_ROUTE, ARRIVED, STARTED, COMPLETED, PAID
FoodDelivery:  ORDER_PLACED, ACCEPTED, PREPARING, READY, ASSIGNED, PICKED_UP, DELIVERED, PAID
Amazon:        ORDER_CONFIRMED, SHIPPED, DELIVERED, CANCELLED
Auction:       BID_PLACED, OUTBID, AUCTION_CLOSED
MeetingScheduler: MEETING_BOOKED, MEETING_CANCELLED
```

---

## 14. Concurrency Toolkit

```
synchronized(privateLock)  Compound check+act (booking, bidding, state transition, rating)
AtomicInteger CAS loop     Stock reservation (Amazon)
AtomicBoolean CAS          One-shot ride assignment (V2)
volatile                   Status fields, driver location
ConcurrentHashMap          All entity maps
CopyOnWriteArrayList       Observers, history
ConcurrentHashMap.remove() One-time-use gate (estimates, tickets)
ScheduledExecutorService   Auction auto-close, ride timeout
```

---

## 15. Cross-Problem Pattern Matrix

```
              Amazon  RideHailing  FoodDelivery  Meeting  Auction  ShoppingCart  Calendar
Strategy        Y     Y(match+price) Y(match+pay) -        -       Y(discount)   -
Observer        Y     Y             Y             Y        Y       -             Y
State Machine   Y     Y(7 states)   Y(10 states)  -        Y       -             -
CAS (stock)     Y     -             -             -        -       Y             -
synchronized    -     Y(driver)     Y(partner)    Y(room)  Y(bid)  -             Y(calendar)
Builder         -     -             -             Y        -       -             Y
Composite Filter-     -             -             Y        -       -             -
Decorator       -     Y(surge)      -             -        -       -             -
Rollback        Y     Y(V2)         -             Y        -       -             -
TTL/Expiry      -     Y(estimate)   -             -        Y       Y(coupon)     -
ScheduledExec   -     Y(timeout)    -             -        Y       -             -
```

---

## 16. Interview Approach (5-minute plan)

```
1. Identify the domain:
   - "Book a room/meeting" -> MeetingScheduler (overlap detection, per-room lock, composite filter)
   - "Ride service" -> RideHailing (matching, tryAssign gate, fare estimate, state machine)
   - "Food delivery" -> FoodDelivery (3-phase lifecycle, late partner assignment, 10-state machine)
   - "E-commerce / Amazon" -> Amazon (catalog search, cart, multi-item reserve+rollback, order lifecycle)
   - "Auction" -> OnlineAuction (synchronized bidding, reserve price, auto-close)
   - "Shopping cart" -> ShoppingCart (discount strategies, coupons, stock validation)

2. Draw the entity model:
   - Orchestrator -> main entities -> binding entity (Order/Ride/Meeting/Bid)
   - State machine for the binding entity

3. Start with the core algorithm:
   - Overlap detection for scheduling
   - Matching + atomic gate for dispatch
   - CAS for stock reservation
   - Synchronized for bidding

4. Add patterns from requirements:
   - "Different pricing" -> Strategy (+ Decorator for surge)
   - "Notifications" -> Observer at every transition
   - "Search/filter" -> Composite Filter or stream pipeline
   - "Rollback on failure" -> Compensation pattern

5. Concurrency:
   - Per-resource lock for compound operations
   - CAS for integer decrements
   - volatile for status and location
   - ScheduledExecutorService for timeouts/auto-close
```
