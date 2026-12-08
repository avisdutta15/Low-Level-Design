# Ride Hailing V2 — Driver-Driven Accept (Fan-Out + Observer)

---

## Domain Notes

```
A RideService manages Riders, Drivers, and coordinates the ride lifecycle.
A Rider requests a ride by providing pickup, drop, and ride type.
  System estimates fare, creates Ride in REQUESTED state, and fans out to nearby drivers.
A Driver implements RideRequestObserver — receives ride offers via onRideAvailable().
  Driver decides to accept or ignore. No blocking call from the system.
  When driver accepts, they call back service.acceptRide(driverId, rideId).
  Driver does NOT accept directly — they call back to the service which validates and assigns.

Fan-out:
  MatchingStrategy.findCandidates() returns top N nearest drivers of matching type.
  Each candidate receives the RideRequest via observer notification.
  All candidates are tracked in rideCandidates map (for "ride taken" cleanup).

Accept race (two CAS gates, no synchronized):
  Gate 1: driver.tryAssign() — CAS: AVAILABLE → ON_RIDE. Ensures driver not grabbed by another ride.
  Gate 2: ride.tryAssign(driver) — AtomicBoolean CAS: false → true. Ensures ride not grabbed by another driver.
  If gate 1 passes but gate 2 fails → driver.release() (rollback).
  First driver through both gates wins. Others silently fail.

Timeout:
  ScheduledExecutorService fires onTimeout() after 30 seconds.
  If ride is still REQUESTED → CANCELLED, notify rider.
  Single thread is enough — timeout handler is a lightweight status check.

After match, the lifecycle is the same as V1:
  MATCHED → DRIVER_EN_ROUTE → ARRIVED → IN_PROGRESS → COMPLETED → PAID.
  Upfront pricing — rider pays estimatedFare.
  Two-way rating — rider rates driver, driver rates rider.

Observer split:
  RideRequestObserver — drivers implement this, receive ride offers + "ride taken" notifications.
  RideStatusObserver — SMS/email observers, receive status updates on state transitions.
  Two separate observer interfaces for two separate concerns.
```

---

## Interaction Flows

### Rider Requests → Fan Out → Driver Accepts

```
1. Rider: requestRide(riderId, pickup, drop, rideType)
   a. Estimate fare: baseFare + perKm × distance + perMin × estimatedMinutes
   b. Create Ride(REQUESTED) with estimatedFare
   c. findCandidates(drivers, pickup, rideType, maxCandidates=5)
      — Filter AVAILABLE + matching vehicle type
      — Sort by distance to pickup
      — Return top 5
   d. If no candidates → CANCELLED, throw "No drivers available"
   e. Store candidates in rideCandidates map
   f. Fan out: for each candidate → driver.onRideAvailable(rideRequest)
      — This is observer notification, not a blocking call
      — Driver sees: rider name, pickup, drop, fare
   g. Schedule timeout: 30 seconds → onTimeout(rideId)
   h. Return Ride (still REQUESTED — not yet matched)

2. Driver receives notification → decides to accept
   a. Driver.onRideAvailable(request):
      — "Alice wants a ride from X to Y for ₹180"
      — If autoAccept → calls service.acceptRide(myId, rideId)
      — If not → ignores (timeout will handle)

3. RideService.acceptRide(driverId, rideId):
   a. Check ride exists and is REQUESTED
   b. Gate 1: driver.tryAssign() — CAS: AVAILABLE → ON_RIDE
      — If fails → return (driver taken by another ride)
   c. Gate 2: ride.tryAssign(driver) — AtomicBoolean CAS: false → true
      — Sets driver on ride, status → MATCHED
      — If fails → driver.release() → return (ride taken by another driver)
   d. Notify losing candidates: rideCandidates.remove(rideId)
      — For each loser: driver.onRideTaken(rideId)
   e. Notify rider: notifyStatus(DRIVER_MATCHED)

4. Timeout (if no one accepts in 30s):
   a. Check ride still REQUESTED
   b. REQUESTED → CANCELLED
   c. Remove from activeRides and rideCandidates
   d. Notify rider: "No drivers accepted"
```

### Ride Lifecycle (after match — same as V1)

```
5. driverEnRoute(rideId):  MATCHED → DRIVER_EN_ROUTE, notify rider
6. driverArrived(rideId):  DRIVER_EN_ROUTE → ARRIVED, notify rider
7. startRide(rideId):      ARRIVED → IN_PROGRESS, set startTime
8. completeRide(rideId):   IN_PROGRESS → COMPLETED
   — actualFare = pricingStrategy.calculateFare(ride)
   — ride.fare = estimatedFare (upfront pricing)
   — Notify: "Estimated: ₹180 | Actual: ₹195 | Charged: ₹180"
9. processPayment(rideId, UPI):
   — Pay estimatedFare
   — COMPLETED → PAID
   — driver.release() → AVAILABLE
   — Move to rideHistory
10. rateRide — two-way, under synchronized(lock)
```

### Cancel

```
cancelRide(rideId, cancelledBy):
  — Only from REQUESTED / MATCHED / DRIVER_EN_ROUTE
  — CANCELLED
  — driver.release() if assigned
  — rideCandidates.remove(rideId) — stop notifying drivers
```

### Race Condition Scenario

```
Ride R1 created, candidates: [Ravi, Priya, Suresh]
All three receive RideRequest via onRideAvailable()

Thread-Ravi:   driver.tryAssign() → ON_RIDE ✓ → ride.tryAssign(Ravi) → true ✓  → WINS
Thread-Priya:  driver.tryAssign() → ON_RIDE ✓ → ride.tryAssign(Priya) → false ✗ → driver.release()
Thread-Suresh: driver.tryAssign() → ON_RIDE ✓ → ride.tryAssign(Suresh) → false ✗ → driver.release()

Result: Ravi matched, Priya + Suresh released back to AVAILABLE.
Priya and Suresh get onRideTaken("R1").
```

### Sequence Diagram

```
Rider           RideService          Driver-A         Driver-B         Timer
  │                 │                    │                │               │
  │ requestRide()   │                    │                │               │
  │────────────────>│                    │                │               │
  │                 │ onRideAvailable()  │                │               │
  │                 │───────────────────>│                │               │
  │                 │ onRideAvailable()  │                │               │
  │                 │────────────────────────────────────>│               │
  │                 │ schedule(30s)      │                │               │
  │                 │────────────────────────────────────────────────────>│
  │  Ride(REQUESTED)│                    │                │               │
  │<────────────────│                    │                │               │
  │                 │                    │                │               │
  │                 │  acceptRide(A, R1) │                │               │
  │                 │<───────────────────│                │               │
  │                 │  tryAssign(A) ✓    │                │               │
  │                 │  ride.tryAssign ✓  │                │               │
  │                 │                    │                │               │
  │                 │  acceptRide(B, R1) │                │               │
  │                 │<──────────────────────────────────-─│               │
  │                 │  tryAssign(B) ✓    │                │               │
  │                 │  ride.tryAssign ✗  │                │               │
  │                 │  B.release()       │                │               │
  │                 │  onRideTaken(R1)   │                │               │
  │                 │───────────────────────────────────>│               │
  │                 │                    │                │               │
  │ DRIVER_MATCHED  │                    │                │               │
  │<────────────────│                    │                │               │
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
    - rideCandidates : ConcurrentHashMap
    - timeoutScheduler : ScheduledExecutorService
    + requestRide(riderId, pickup, drop, type) : Ride
    + acceptRide(driverId, rideId)
    + driverEnRoute(rideId)
    + completeRide(rideId) : double
    + processPayment(rideId, paymentMode)
    + cancelRide(rideId, cancelledBy)
}

class Driver implements RideRequestObserver {
    - id : String
    - location : volatile Location
    - status : DriverStatus
    - lock : Object
    - acceptRideCallback : BiConsumer
    + tryAssign() : boolean
    + release()
    + onRideAvailable(RideRequest)
    + onRideTaken(rideId)
}

class Ride {
    - id : String
    - rider : Rider
    - driver : Driver
    - status : volatile RideStatus
    - assigned : AtomicBoolean
    + tryAssign(Driver) : boolean
    + transition(expected, next)
}

interface RideRequestObserver {
    + onRideAvailable(RideRequest)
    + onRideTaken(rideId)
}

interface RideStatusObserver {
    + onNotification(RideNotification)
}

class SMSObserver implements RideStatusObserver

class RideRequest {
    - rideId : String
    - riderName : String
    - pickup : Location
    - drop : Location
    - estimatedFare : double
}

RideService --> Driver : fans out RideRequest
RideService --> Ride : manages
RideService --> RideStatusObserver : notifies
Driver ..|> RideRequestObserver : implements
Driver --> RideService : calls acceptRide (callback)
Ride --> Rider : has
Ride --> Driver : assigned via CAS

note right of Ride
  Two CAS gates:
  1. driver.tryAssign() → AVAILABLE → ON_RIDE
  2. ride.tryAssign(driver) → AtomicBoolean false → true
  First through both wins.
end note

@enduml
```
