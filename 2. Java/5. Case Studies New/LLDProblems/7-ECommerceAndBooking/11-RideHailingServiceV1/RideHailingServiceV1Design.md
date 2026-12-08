# Ride Hailing System — LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Domain Notes](#2-domain-notes)
- [3. Requirements](#3-requirements)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Fare Estimation](#6-fare-estimation)
- [7. Matching](#7-matching)
- [8. Pricing](#8-pricing)
- [9. Observer](#9-observer)
- [10. Interaction Flows](#10-interaction-flows)
- [11. Design Patterns](#11-design-patterns)
- [12. Concurrency](#12-concurrency)
- [13. Quick Reference — Interview Flow](#13-quick-reference--interview-flow)
- [14. Comparison with Previous Systems](#14-comparison-with-previous-systems)

---

## 1. Problem Statement

Design a ride hailing service (Uber/Ola) where riders request rides, the system matches them with nearby drivers, tracks the ride through a state machine, calculates fares with upfront pricing, processes payments, and supports two-way ratings — all in a thread-safe manner.

---

## 2. Domain Notes

```
A RideService manages Riders and Drivers and coordinates the ride lifecycle.
A Rider requests a ride by first getting a FareEstimate, then choosing a ride type.
A Driver has a location, status (AVAILABLE/ON_RIDE/OFFLINE), and a Vehicle.
A Vehicle has a type (AUTO, MINI, SEDAN, SUV) — ride type must match vehicle type.
A Ride is the core entity — links rider, driver, locations, timestamps, fares, and status.

Fare Estimation:
  Rider calls getEstimate(pickup, drop) → gets a FareEstimate with options for each ride type.
  FareEstimate has a TTL (5 min default). Expired estimates are rejected.
  Estimate is one-time use — removed from the map on requestRide.
  This prevents stale pricing and replay attacks.

Ride Request:
  Rider passes estimateId + chosen rideType → system validates estimate, locks in estimatedFare.
  MatchingService finds nearest available driver with matching vehicle type.
  Driver.tryAssign() is the atomic gate — synchronized(lock), AVAILABLE → ON_RIDE, only one thread wins.

Ride State Machine:
  REQUESTED → MATCHED → DRIVER_EN_ROUTE → ARRIVED → IN_PROGRESS → COMPLETED → PAID
  Can also be CANCELLED from REQUESTED/MATCHED/DRIVER_EN_ROUTE.
  Each transition uses validateAndTransition(expected, next).

Upfront Pricing:
  Rider pays the estimatedFare (locked in at request time), not the actual fare.
  Actual fare is calculated on completion for platform accounting.
  Difference absorbed by the platform.

Payment via PaymentModeStrategy (UPI, Cash — reused pattern).

Rating — two-way:
  Rider rates driver, driver rates rider (both after PAID).
  Rating stored on Ride, average updated on Driver/Rider under synchronized(lock).

Notification — observer on ride state changes.
  Rider + driver both notified at each transition.

Location — simple (lat, lng) value object with Euclidean distanceTo().
  volatile on Driver.location — written by driver, read by matching service.
```

---

## 3. Requirements

### Functional
1. Rider gets fare estimates for all ride types (with availability + ETA)
2. Estimates have a TTL — expired estimates rejected
3. Rider chooses a type, requests ride with locked-in estimated fare
4. System matches nearest available driver with matching vehicle type
5. Ride goes through state machine: REQUESTED → ... → PAID
6. Cancel before IN_PROGRESS releases driver
7. Upfront pricing — rider pays estimated fare
8. Two-way rating after payment
9. SMS/notification on every state change

### Non-Functional
1. Thread-safety: concurrent ride requests don't double-assign a driver
2. Driver.tryAssign() is the atomic gate — synchronized per driver
3. Ride.status is volatile — visible across threads
4. Driver.location is volatile — read by matching, written by driver
5. Rating updates under synchronized(lock) — atomic read-modify-write
6. Extensible: new matching strategies, pricing, payment modes

---

## 4. Core Entities (Top-Down)

```
RideService (orchestrator)
  ├── Map<String, Rider> riders
  ├── Map<String, Driver> drivers
  ├── Map<String, Ride> activeRides
  ├── Map<String, FareEstimate> estimates    (TTL-based, one-time use)
  ├── List<Ride> rideHistory
  ├── MatchingService → MatchingStrategy
  ├── PricingStrategy
  ├── FareEstimationService
  ├── List<RideObserver> observers
  │
  ├── Rider (id, name, phone, rating)
  ├── Driver (id, name, phone, location, vehicle, status, rating, lock)
  │     └── Vehicle (id, type, plateNumber)
  ├── Ride (id, rider, driver, pickup, drop, rideType, status, estimatedFare, fare, timestamps, ratings)
  ├── FareEstimate (id, options, pickup, drop, createdAt, TTL)
  │     └── List<RideOption> (type, estimatedFare, ETA, available)
  └── Location (lat, lng — value object)
```

---

## 5. Entity Details

### RideService

| Field/Method | Description |
|---|---|
| `Map<String, Rider> riders` | ConcurrentHashMap |
| `Map<String, Driver> drivers` | ConcurrentHashMap |
| `Map<String, Ride> activeRides` | ConcurrentHashMap — ongoing rides |
| `Map<String, FareEstimate> estimates` | ConcurrentHashMap — pending estimates with TTL |
| `List<Ride> rideHistory` | CopyOnWriteArrayList — completed rides |
| `List<RideObserver> observers` | CopyOnWriteArrayList |
| `getEstimate(pickup, drop) → FareEstimate` | Generate estimate, store in map, return to rider |
| `requestRide(riderId, estimateId, rideType) → Ride` | Validate estimate (TTL + one-time use) → match driver → lock in fare |
| `requestRide(riderId, pickup, drop, rideType) → Ride` | Legacy: auto-creates estimate internally |
| `driverEnRoute(rideId)` | MATCHED → DRIVER_EN_ROUTE |
| `driverArrived(rideId)` | DRIVER_EN_ROUTE → ARRIVED |
| `startRide(rideId)` | ARRIVED → IN_PROGRESS, set startTime |
| `completeRide(rideId) → double` | IN_PROGRESS → COMPLETED, calculate actual fare, charge estimated |
| `processPayment(rideId, paymentMode)` | COMPLETED → PAID, release driver |
| `cancelRide(rideId, cancelledBy)` | Cancel if before IN_PROGRESS, release driver |
| `rateRide(rideId, raterId, score)` | Two-way: rider rates driver or driver rates rider |

### Rider

| Field/Method | Description |
|---|---|
| `String id, name, phone` | Identity |
| `double totalRating, int ratingCount` | Guarded by synchronized(lock) |
| `addRating(score)` | synchronized(lock) — atomic update |
| `getAvgRating()` | synchronized(lock) — consistent read |

Rider has no location — pickup is passed explicitly in `getEstimate(pickup, drop)` and stored on the Ride.

### Driver

| Field/Method | Description |
|---|---|
| `String id, name, phone` | Identity |
| `volatile Location location` | Read by matching, written by driver updates |
| `Vehicle vehicle` | Driver's vehicle |
| `DriverStatus status` | AVAILABLE, ON_RIDE, OFFLINE — guarded by synchronized(lock) |
| `Object lock` | Private lock for status + rating |
| `tryAssign() → boolean` | synchronized(lock): AVAILABLE → ON_RIDE, atomic gate |
| `release()` | synchronized(lock): ON_RIDE → AVAILABLE |
| `goOnline() / goOffline()` | synchronized(lock) |
| `addRating(score)` | synchronized(lock) — atomic update |
| `getAvgRating()` | synchronized(lock) — consistent read |

### Vehicle

| Field/Method | Description |
|---|---|
| `String id` | Vehicle id |
| `RideType type` | AUTO, MINI, SEDAN, SUV |
| `String plateNumber` | License plate |

### Location (value object)

| Field/Method | Description |
|---|---|
| `double lat, lng` | Coordinates |
| `distanceTo(Location) → double` | Euclidean distance (simplified) |

### Ride

| Field/Method | Description |
|---|---|
| `String id` | UUID (first 8 chars) |
| `Rider rider` | Who requested |
| `Driver driver` | Who was matched (set after match) |
| `Location pickup, drop` | Route endpoints |
| `RideType rideType` | AUTO, MINI, SEDAN, SUV |
| `volatile RideStatus status` | State machine — visible across threads |
| `double estimatedFare` | Locked in from FareEstimate at request time |
| `double fare` | Set on completion — rider pays estimatedFare |
| `LocalDateTime requestTime, startTime, endTime` | Timestamps |
| `int riderRating, driverRating` | Two-way ratings (0 = not rated) |
| `transition(expected, next)` | Validate and transition state |

### FareEstimate (TTL-based, one-time use)

| Field/Method | Description |
|---|---|
| `String id` | UUID (first 8 chars) |
| `List<RideOption> options` | One option per ride type |
| `Location pickup, drop` | Route for this estimate |
| `LocalDateTime createdAt` | When generated |
| `Duration ttl` | Default 5 minutes |
| `isExpired() → boolean` | now > createdAt + ttl |
| `getOption(RideType) → RideOption` | Find option by type |

### RideOption

| Field/Method | Description |
|---|---|
| `RideType type` | Which type |
| `double estimatedFare` | Fare for this type |
| `int estimatedMinutes` | ETA |
| `boolean available` | Are drivers of this type online? |

---

## 6. Fare Estimation

```
FareEstimationService
├── getEstimate(pickup, drop, drivers) → FareEstimate
│
│   For each RideType:
│     fare = baseFare + (perKmRate × distance) + (perMinRate × estimatedMinutes)
│     estimatedMinutes = ceil(distance / AVG_SPEED)
│     available = any driver of this type AVAILABLE?
│     Create RideOption(type, fare, minutes, available)
│
│   Return FareEstimate(options, pickup, drop, TTL=5min)

Rate table:
  AUTO:  base=₹30,  perKm=₹10,  perMin=₹1
  MINI:  base=₹50,  perKm=₹12,  perMin=₹1.5
  SEDAN: base=₹80,  perKm=₹15,  perMin=₹2
  SUV:   base=₹120, perKm=₹20,  perMin=₹3
```

**Estimate vs Actual:**
```
Estimated: uses straight-line distance + average speed → predicted minutes
Actual:    uses same distance + real elapsed time (Duration between start and end)

Rider pays estimated (upfront pricing). Difference absorbed by platform.
```

**TTL + One-time use:**
```
1. getEstimate() → stored in estimates map with TTL
2. requestRide(estimateId) → estimates.remove(estimateId)
   — If null → "Estimate not found or already used"
   — If expired → "Estimate expired, please refresh"
3. Prevents stale pricing and replay
```

---

## 7. Matching

```
MatchingStrategy (interface)
├── Driver findDriver(List<Driver> available, Location pickup, RideType type)
│
├── NearestFirstStrategy    — closest driver with matching vehicle type

MatchingService (wraps strategy)
├── match(drivers, pickup, rideType) → Driver
│   1. Filter: status == AVAILABLE && vehicle.type == rideType
│   2. Delegate to strategy
│   3. Return best match (or null)
```

```java
// NearestFirstStrategy
public Driver findDriver(List<Driver> available, Location pickup, RideType type) {
    Driver nearest = null;
    double minDist = Double.MAX_VALUE;
    for (Driver d : available) {
        double dist = d.getLocation().distanceTo(pickup);
        if (dist < minDist) { minDist = dist; nearest = d; }
    }
    return nearest;
}
```

**Race condition handled by tryAssign():**
```
Thread 1: match() returns Driver A → tryAssign() → synchronized → AVAILABLE → ON_RIDE ✓
Thread 2: match() returns Driver A → tryAssign() → synchronized → already ON_RIDE → false
Thread 2: retry or fail
```

---

## 8. Pricing

```
PricingStrategy (interface)
├── double calculateFare(Ride ride)
│
├── StandardPricing    — baseFare + (perKm × distance) + (perMin × actualMinutes)
├── SurgePricing       — Decorator: wraps base strategy × surgeMultiplier
```

```java
// StandardPricing
public double calculateFare(Ride ride) {
    double[] rate = rates.get(ride.getRideType());
    double distance = ride.getPickup().distanceTo(ride.getDrop());
    long minutes = Duration.between(ride.getStartTime(), ride.getEndTime()).toMinutes();
    return rate[0] + (rate[1] * distance) + (rate[2] * minutes);
}

// SurgePricing (Decorator on Strategy)
public double calculateFare(Ride ride) {
    return base.calculateFare(ride) * surgeMultiplier;
}
```

---

## 9. Observer

```
RideObserver (interface)
├── onEvent(RideEventData data)

RideEventData
├── RideEvent event       — DRIVER_MATCHED, DRIVER_EN_ROUTE, etc.
├── String rideId
├── String riderName
├── String driverName
├── String message

RideEvent (enum)
├── RIDE_REQUESTED, DRIVER_MATCHED, DRIVER_EN_ROUTE, DRIVER_ARRIVED
├── RIDE_STARTED, RIDE_COMPLETED, RIDE_PAID, RIDE_CANCELLED

Concrete:
├── SMSNotificationObserver — prints notifications for rider + driver
```

---

## 10. Interaction Flows

### Get Estimate → Choose → Request Ride
```
1. Rider: getEstimate(pickup, drop) → FareEstimate
   — Generates options for all ride types (fare, ETA, availability)
   — Stored in estimates map with TTL

2. Rider sees:
     AUTO  | ₹80  | ~3 min
     MINI  | ₹120 | ~3 min (no drivers)
     SEDAN | ₹180 | ~3 min
     SUV   | ₹250 | ~3 min (no drivers)

3. Rider picks SEDAN

4. requestRide(riderId, estimateId, SEDAN):
   a. estimates.remove(estimateId) — one-time use
   b. isExpired() check — reject if > 5 min old
   c. getOption(SEDAN) — check available
   d. Create Ride, set estimatedFare = ₹180
   e. MatchingService.match() — find nearest SEDAN driver
   f. driver.tryAssign() — atomic: AVAILABLE → ON_RIDE
   g. Ride: REQUESTED → MATCHED
   h. notifyObservers(DRIVER_MATCHED)
```

### Ride Lifecycle
```
5. driverEnRoute(rideId):  MATCHED → DRIVER_EN_ROUTE, notify rider
6. driverArrived(rideId):  DRIVER_EN_ROUTE → ARRIVED, notify rider
7. startRide(rideId):      ARRIVED → IN_PROGRESS, set startTime
8. completeRide(rideId):   IN_PROGRESS → COMPLETED, set endTime
   — actualFare = pricingStrategy.calculateFare(ride) (real time)
   — ride.fare = estimatedFare (rider pays upfront price)
   — notify: "Estimated: ₹180, Actual: ₹195, Charged: ₹180"
```

### Payment + Rating
```
9. processPayment(rideId, UPI):
   — paymentMode.pay(ride.fare)
   — COMPLETED → PAID
   — driver.release() → AVAILABLE
   — Move to rideHistory

10. rateRide(rideId, riderId, 5)  — rider rates driver
    rateRide(rideId, driverId, 4) — driver rates rider
    — synchronized(lock) on each: totalRating += score, ratingCount++
```

### Cancel
```
cancelRide(rideId, cancelledBy):
  — Only from REQUESTED, MATCHED, DRIVER_EN_ROUTE
  — status → CANCELLED
  — driver.release() if assigned
  — Remove from activeRides
```

---

## 11. Design Patterns

| Pattern | Where | Why |
|---------|-------|-----|
| **Strategy** | MatchingStrategy (nearest, rating-based) | Pluggable driver matching |
| **Strategy** | PricingStrategy (standard, surge) | Pluggable fare calculation |
| **Decorator** | SurgePricing wraps StandardPricing | Surge multiplier on base fare |
| **Observer** | RideObserver for status notifications | Decouple notification from ride flow |
| **State Machine** | RideStatus with validateAndTransition | Ride lifecycle |
| **Value Object** | Location (lat, lng, distanceTo), FareEstimate (TTL) | Immutable, safe to share |
| **Builder** | Legacy requestRide auto-creates estimate | Clean request construction |

---

## 12. Concurrency

| Component | Mechanism | Why |
|---|---|---|
| Driver.tryAssign() | synchronized(lock): AVAILABLE → ON_RIDE | Only one ride gets the driver |
| Driver.release() | synchronized(lock): ON_RIDE → AVAILABLE | Safe status change |
| Driver.status | Guarded by lock (not volatile — all access via synchronized) | Consistent under lock |
| Driver.location | volatile | Read by matching, written by driver — no lock needed |
| Driver.addRating() | synchronized(lock) | Atomic read-modify-write on totalRating + ratingCount |
| Rider.addRating() | synchronized(lock) | Same |
| Ride.status | volatile | Read by external checks, written in transitions |
| riders, drivers, activeRides, estimates | ConcurrentHashMap | Thread-safe maps |
| rideHistory, observers | CopyOnWriteArrayList | Append-only, safe iteration |

### Key race: two rides match the same driver
```
Thread 1: match() → Driver A → tryAssign() → lock → AVAILABLE → ON_RIDE → true ✓
Thread 2: match() → Driver A → tryAssign() → lock → ON_RIDE → false ✗
Thread 2: fails, rider retries
```
`tryAssign()` is the atomic gate — same pattern as `Room.book()` in Meeting Scheduler.

### Why volatile on Ride.status but not Driver.status?
- `Driver.status`: every read/write goes through synchronized(lock) methods — lock provides visibility
- `Ride.status`: read by external code (e.g., `ride.getStatus() == COMPLETED` in processPayment) without a lock — needs volatile

### Estimate map: ConcurrentHashMap.remove() as one-time use gate
```
estimates.remove(estimateId) → only one thread gets the estimate
If null → already used by another request
```

---

## 13. Quick Reference — Interview Flow

```
1. State problem → "Rider requests, system matches driver, ride lifecycle, payment"
2. Entities → RideService, Rider, Driver, Vehicle, Ride, Location, FareEstimate
3. Fare estimate → FareEstimationService returns options with TTL, one-time use
4. Request → validate estimate (TTL + used) → lock in estimatedFare → match driver
5. Matching → MatchingStrategy (nearest-first), filter by vehicle type + AVAILABLE
6. Driver assignment → tryAssign() synchronized, only one thread wins
7. State machine → REQUESTED → MATCHED → EN_ROUTE → ARRIVED → IN_PROGRESS → COMPLETED → PAID
8. Upfront pricing → rider pays estimatedFare, actual calculated for platform
9. SurgePricing → Decorator wrapping StandardPricing × multiplier
10. Payment → PaymentModeStrategy (reused)
11. Rating → two-way, synchronized(lock) for atomic update
12. Observer → SMS on every state change
13. Concurrency → tryAssign atomic gate, volatile on location + ride status, ConcurrentHashMap
```

---

## PlantUML Class Diagram

```plantuml
@startuml
skinparam classAttributeIconSize 0

class RideService {
    - riders : ConcurrentHashMap
    - drivers : ConcurrentHashMap
    - activeRides : ConcurrentHashMap
    - estimates : ConcurrentHashMap
    + getEstimate(pickup, drop) : FareEstimate
    + requestRide(riderId, estimateId, type) : Ride
    + driverEnRoute(rideId)
    + driverArrived(rideId)
    + startRide(rideId)
    + completeRide(rideId) : double
    + processPayment(rideId, paymentMode)
    + cancelRide(rideId, cancelledBy)
    + rateRide(rideId, raterId, score)
}

class Rider {
    - id : String
    - name : String
    - phone : String
    - totalRating : double
    - lock : Object
}

class Driver {
    - id : String
    - name : String
    - location : volatile Location
    - vehicle : Vehicle
    - status : DriverStatus
    - lock : Object
    + tryAssign() : boolean
    + release()
}

class Vehicle {
    - id : String
    - type : RideType
    - plateNumber : String
}

class Ride {
    - id : String
    - rider : Rider
    - driver : Driver
    - pickup : Location
    - drop : Location
    - status : volatile RideStatus
    - estimatedFare : double
    - fare : double
    + transition(expected, next)
}

class FareEstimate {
    - id : String
    - options : List<RideOption>
    - pickup : Location
    - drop : Location
    - createdAt : LocalDateTime
    - ttl : Duration
    + isExpired() : boolean
    + getOption(RideType) : RideOption
}

class RideOption {
    - type : RideType
    - estimatedFare : double
    - estimatedMinutes : int
    - available : boolean
}

class Location {
    - lat : double
    - lng : double
    + distanceTo(Location) : double
}

interface MatchingStrategy {
    + findDriver(available, pickup, type) : Driver
}
class NearestFirstStrategy implements MatchingStrategy

interface PricingStrategy {
    + calculateFare(Ride) : double
}
class StandardPricing implements PricingStrategy
class SurgePricing implements PricingStrategy

interface PaymentModeStrategy {
    + pay(amount) : PaymentResult
}
class UPIPayment implements PaymentModeStrategy
class CashPayment implements PaymentModeStrategy

interface RideObserver {
    + onEvent(RideEventData)
}
class SMSNotificationObserver implements RideObserver

enum RideStatus {
    REQUESTED
    MATCHED
    DRIVER_EN_ROUTE
    ARRIVED
    IN_PROGRESS
    COMPLETED
    PAID
    CANCELLED
}

enum RideType {
    AUTO
    MINI
    SEDAN
    SUV
}

enum DriverStatus {
    AVAILABLE
    ON_RIDE
    OFFLINE
}

RideService --> Rider : manages
RideService --> Driver : manages
RideService --> Ride : tracks
RideService --> FareEstimate : stores
RideService --> RideObserver : notifies
Ride --> Rider : has
Ride --> Driver : assigned
Ride --> Location : pickup/drop
Driver --> Vehicle : has
FareEstimate --> RideOption : contains
SurgePricing --> PricingStrategy : wraps (decorator)

@enduml
```

---

## 14. Comparison with Previous Systems

| Concept | Meeting Scheduler | Restaurant | Ride Hailing |
|---------|-------------------|------------|--------------|
| Resource | Room | Table | Driver |
| Atomic gate | Room.book() synchronized | Table status | Driver.tryAssign() synchronized |
| State machine | N/A | OrderItem (per-item) | Ride (7 states) |
| Matching | User picks room / autoBook | N/A | MatchingStrategy (system picks driver) |
| Pricing | N/A | Bill decorator | StandardPricing + SurgePricing (decorator on strategy) |
| Estimate with TTL | N/A | N/A | FareEstimate (5 min TTL, one-time use) |
| Two-way interaction | N/A | N/A | Rider + Driver rate each other |
| Observer | Email on book/cancel | Kitchen → Waiter | SMS on all state changes |
| volatile | N/A | N/A | Driver.location, Ride.status |
| New concepts | Interval overlap, builder, composite filter | Producer-consumer, bill decorator | Matching strategy, fare estimation with TTL, upfront pricing, surge decorator, two-way rating |

### Project Structure
```
_8_RideHailing/
├── entities/
│   ├── RideService.java         (orchestrator: estimate → request → lifecycle → pay → rate)
│   ├── Ride.java                (state machine, estimatedFare + fare)
│   ├── Rider.java               (rating with lock, no location)
│   ├── Driver.java              (tryAssign/release with lock, volatile location, rating)
│   ├── Vehicle.java             (type: AUTO/MINI/SEDAN/SUV)
│   ├── Location.java            (value object, distanceTo)
│   ├── FareEstimate.java        (TTL, one-time use, options per type)
│   └── RideOption.java          (type, fare, ETA, available)
├── matching/
│   ├── MatchingStrategy.java    (interface)
│   ├── NearestFirstStrategy.java
│   └── MatchingService.java     (filter + delegate)
├── pricing/
│   ├── PricingStrategy.java     (interface)
│   ├── StandardPricing.java     (base + perKm + perMin)
│   ├── SurgePricing.java        (decorator: base × multiplier)
│   └── FareEstimationService.java (generates FareEstimate with options)
├── observer/
│   ├── RideObserver.java
│   ├── RideEventData.java
│   └── SMSNotificationObserver.java
├── payment/
│   ├── PaymentModeStrategy.java
│   ├── PaymentResult.java
│   ├── CashPayment.java
│   └── UPIPayment.java
├── enums/
│   ├── RideStatus.java          (REQUESTED → ... → PAID, CANCELLED)
│   ├── RideType.java            (AUTO, MINI, SEDAN, SUV)
│   ├── DriverStatus.java        (AVAILABLE, ON_RIDE, OFFLINE)
│   └── RideEvent.java           (notification event types)
├── Main.java
└── RideHailing_Design.md
```
