# Hotel Management System — LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Domain Notes](#2-domain-notes)
- [3. Requirements](#3-requirements)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Interaction Flows](#6-interaction-flows)
- [7. PlantUML Class Diagram](#7-plantuml-class-diagram)
- [8. Design Patterns](#8-design-patterns)
- [9. Concurrency](#9-concurrency)
- [10. Quick Reference — Interview Flow](#10-quick-reference--interview-flow)
- [11. Comparison with Previous Systems](#11-comparison-with-previous-systems)

---

## 1. Problem Statement

Design a hotel management system supporting room booking with date-range availability, check-in/out with billing, room services during stay, cancellation with refund policy, housekeeping tracking, and pluggable payment — with thread-safe overlapping date detection.

---

## 2. Domain Notes

```
A HotelManagementSystem manages Rooms, Guests, Reservations, and Services.
A Room has a type (STANDARD/DELUXE/FAMILY_SUITE), price per night, and a status lifecycle:
  AVAILABLE → RESERVED (booked) → OCCUPIED (checked in) → MAINTENANCE (checked out) → AVAILABLE (cleaned)
A Guest has contact info and a reservation history.

Reservation is the core entity — links a Guest to a Room for a date range (checkIn → checkOut).
  Status: CONFIRMED → CHECKED_IN → CHECKED_OUT, or CANCELLED.
  Availability check uses date overlap detection (same as Meeting Scheduler with TimeSlots):
    overlap = max(checkIn1, checkIn2).isBefore(min(checkOut1, checkOut2))

Room Services (laundry, minibar, dining) are added during stay and billed at checkout.
Bill = (nights × roomRate) + sum(service prices).

Cancellation: full refund if 24+ hours before checkIn, no refund otherwise.

Housekeeping: after checkout, room goes to MAINTENANCE.
  Staff logs cleaning tasks. Room marked AVAILABLE after cleaning.

Concurrency: Room.book() is synchronized on a private lock — atomic overlap check + add.
  Same pattern as Meeting Scheduler's Room.book().
```

---

## 3. Requirements

### Functional
1. Book rooms of different types (STANDARD, DELUXE, FAMILY_SUITE)
2. Search available rooms by type, dates, and price
3. Check in and check out guests
4. Add room services during stay (laundry, minibar, room dining)
5. Generate bill at checkout (room cost + services)
6. Cancel reservation with refund policy (24h rule)
7. Housekeeping log and room turnover
8. Guest reservation history
9. Payment via credit card, cash

### Non-Functional
1. Thread-safe room booking — no double-booking for overlapping dates
2. Synchronized per-room lock for atomic availability check
3. Extensible — new room types, services, payment modes

---

## 4. Core Entities (Top-Down)

```
HotelManagementSystem (orchestrator)
  ├── Map<String, Room> rooms
  ├── Map<String, Guest> guests
  ├── Map<String, Reservation> reservations
  ├── Map<String, RoomService> serviceCatalog
  ├── List<HousekeepingLog> housekeepingLogs
  ├── List<HotelObserver> observers
  │
  ├── Room (id, type, price, floor, status, reservations list, private lock)
  ├── Guest (id, name, phone, email, reservation history)
  ├── Reservation (id, guest, room, checkIn, checkOut, status, services list)
  ├── RoomService (id, name, price — catalog item)
  ├── HousekeepingLog (roomId, task, staff, timestamp)
  └── Bill (roomCost, servicesCost, total)
```

---

## 5. Entity Details

### Room

| Field/Method | Description |
|---|---|
| `String id` | Room number ("101", "301") |
| `RoomType type` | STANDARD, DELUXE, FAMILY_SUITE |
| `double pricePerNight` | Nightly rate |
| `int floor` | Floor number |
| `volatile RoomStatus status` | AVAILABLE → RESERVED → OCCUPIED → MAINTENANCE → AVAILABLE |
| `List<Reservation> reservations` | All reservations for this room |
| `Object lock` | Private lock for atomic overlap check |
| `isAvailable(checkIn, checkOut) → boolean` | synchronized — no overlapping CONFIRMED/CHECKED_IN reservations |
| `book(Reservation) → boolean` | synchronized — inline overlap check + add (atomic) |
| `cancel(reservationId) → boolean` | synchronized — remove reservation |

### Reservation

| Field/Method | Description |
|---|---|
| `String id` | UUID |
| `Guest guest, Room room` | Who and where |
| `LocalDate checkIn, checkOut` | Date range |
| `ReservationStatus status` | CONFIRMED → CHECKED_IN → CHECKED_OUT, CANCELLED |
| `List<RoomService> services` | Services added during stay |
| `getNights() → long` | ChronoUnit.DAYS.between(checkIn, checkOut) |
| `transition(expected, next)` | Synchronized state validation |

### Bill

| Field/Method | Description |
|---|---|
| `double roomCost` | nights × pricePerNight |
| `double servicesCost` | sum of service prices |
| `double total` | roomCost + servicesCost |

### HousekeepingLog

| Field/Method | Description |
|---|---|
| `String roomId, staffName` | Which room, who cleaned |
| `HousekeepingTask task` | CLEANED, INSPECTED, MAINTENANCE |
| `LocalDateTime timestamp` | When |

---

## 6. Interaction Flows

### Search + Book
```
1. searchRooms(checkIn, checkOut, type, maxPrice):
   Filter rooms: type match + price match + room.isAvailable(dates)

2. makeReservation(guestId, roomId, checkIn, checkOut):
   synchronized(room.lock) {
     Check date overlap with existing CONFIRMED/CHECKED_IN reservations
     overlap = max(checkIn, r.checkIn).isBefore(min(checkOut, r.checkOut))
     If overlap → return false (not available)
     Add reservation to room's list → return true
   }
   room.status → RESERVED
   notify(RESERVATION_CONFIRMED)
```

### Check In → Services → Check Out
```
3. checkIn(reservationId):
   CONFIRMED → CHECKED_IN, room → OCCUPIED

4. addServiceToReservation(reservationId, serviceId):
   Must be CHECKED_IN. reservation.services.add(service)

5. checkOut(reservationId, paymentMode):
   CHECKED_IN → CHECKED_OUT
   Bill:
     roomCost = nights × pricePerNight
     servicesCost = sum(service.price)
     total = roomCost + servicesCost
   paymentMode.pay(total)
   room → MAINTENANCE
```

### Housekeeping Turnover
```
6. After checkout: room is MAINTENANCE
   logHousekeeping(roomId, CLEANED, "Staff Name") → append log
   markRoomClean(roomId) → MAINTENANCE → AVAILABLE
   Room ready for next guest
```

### Cancel + Refund
```
7. cancelReservation(reservationId):
   CONFIRMED → CANCELLED
   Remove from room's reservation list
   Refund: hours until checkIn >= 24 → "Full refund" else "No refund"
   If no active reservations → room → AVAILABLE
```

### Date Overlap Detection
```
overlap = max(checkIn1, checkIn2).isBefore(min(checkOut1, checkOut2))

|-------|             |-------|
   |-------|    → overlaps

|-------|
          |-------|   → no overlap (back-to-back OK)
```

---

## 7. PlantUML Class Diagram

```plantuml
@startuml
skinparam classAttributeIconSize 0

class HotelManagementSystem {
    - rooms : ConcurrentHashMap
    - guests : ConcurrentHashMap
    - reservations : ConcurrentHashMap
    - serviceCatalog : ConcurrentHashMap
    - housekeepingLogs : CopyOnWriteArrayList
    - observers : CopyOnWriteArrayList
    + searchRooms(checkIn, checkOut, type, maxPrice) : List<Room>
    + makeReservation(guestId, roomId, checkIn, checkOut) : Reservation
    + cancelReservation(reservationId)
    + checkIn(reservationId)
    + checkOut(reservationId, paymentMode) : Bill
    + addServiceToReservation(reservationId, serviceId)
    + logHousekeeping(roomId, task, staffName)
    + markRoomClean(roomId)
}

class Room {
    - id : String
    - type : RoomType
    - pricePerNight : double
    - floor : int
    - status : volatile RoomStatus
    - reservations : List<Reservation>
    - lock : Object
    + isAvailable(checkIn, checkOut) : boolean
    + book(Reservation) : boolean
    + cancel(reservationId) : boolean
}

class Guest {
    - id : String
    - name : String
    - phone : String
    - email : String
    - reservationIds : CopyOnWriteArrayList
}

class Reservation {
    - id : String
    - guest : Guest
    - room : Room
    - checkIn : LocalDate
    - checkOut : LocalDate
    - status : ReservationStatus
    - services : List<RoomService>
    + getNights() : long
    + transition(expected, next)
    + addService(RoomService)
}

class RoomService {
    - id : String
    - name : String
    - price : double
}

class Bill {
    - roomCost : double
    - servicesCost : double
    - total : double
}

class HousekeepingLog {
    - roomId : String
    - task : HousekeepingTask
    - staffName : String
    - timestamp : LocalDateTime
}

interface HotelObserver {
    + onEvent(HotelNotification)
}
class SMSHotelObserver implements HotelObserver

interface PaymentModeStrategy {
    + pay(amount) : PaymentResult
}
class CreditCardPayment implements PaymentModeStrategy
class CashPayment implements PaymentModeStrategy

enum RoomType {
    STANDARD
    DELUXE
    FAMILY_SUITE
}

enum RoomStatus {
    AVAILABLE
    RESERVED
    OCCUPIED
    MAINTENANCE
}

enum ReservationStatus {
    CONFIRMED
    CHECKED_IN
    CHECKED_OUT
    CANCELLED
}

enum HousekeepingTask {
    CLEANED
    INSPECTED
    MAINTENANCE
}

HotelManagementSystem --> Room : manages
HotelManagementSystem --> Guest : manages
HotelManagementSystem --> Reservation : tracks
HotelManagementSystem --> RoomService : catalogs
HotelManagementSystem --> HousekeepingLog : logs
HotelManagementSystem --> HotelObserver : notifies
Room --> Reservation : has date-range bookings
Reservation --> Guest : for
Reservation --> Room : on
Reservation --> RoomService : services during stay

@enduml
```

---

## 8. Design Patterns

| Pattern | Where | Why |
|---------|-------|-----|
| **Strategy** | PaymentModeStrategy (card, cash) | Pluggable payment |
| **Observer** | HotelObserver — confirm, checkIn, checkOut, cancel | Decoupled notifications |
| **Synchronized** | Room.book() with private lock | Atomic overlap check + reserve |
| **Filter/Criteria** | Room search by type + dates + price | Composable search |
| **State Machine** | ReservationStatus + RoomStatus | Lifecycle transitions |

---

## 9. Concurrency

| Component | Mechanism | Why |
|---|---|---|
| `Room.book()` | `synchronized(lock)` — private lock | Atomic overlap check + add reservation |
| `Room.cancel()` | `synchronized(lock)` | Safe removal |
| `Room.isAvailable()` | `synchronized(lock)` | Consistent read of reservation list |
| `Room.status` | `volatile` | Visible across threads |
| `Reservation.transition()` | `synchronized` | Atomic state change |
| rooms, guests, reservations, serviceCatalog | ConcurrentHashMap | Thread-safe |
| housekeepingLogs, observers | CopyOnWriteArrayList | Append-only, safe iteration |

### Why private lock (not synchronized(this))?
Same rationale as Meeting Scheduler — `synchronized(this)` exposes the Room as a lock target.
Private lock prevents external interference.

---

## 10. Quick Reference — Interview Flow

```
1. "Hotel: rooms, guests, reservations, services, billing, housekeeping"
2. Entities: Room, Guest, Reservation, RoomService, HousekeepingLog, Bill
3. Room types: STANDARD/DELUXE/FAMILY_SUITE
4. Room status lifecycle: AVAILABLE → RESERVED → OCCUPIED → MAINTENANCE → AVAILABLE
5. Book: synchronized(room.lock) { overlap check + add reservation } — atomic
6. Overlap: max(checkIn1, checkIn2).isBefore(min(checkOut1, checkOut2))
7. Check in: CONFIRMED → CHECKED_IN → room OCCUPIED
8. Services during stay: laundry, minibar, dining → added to reservation
9. Check out: bill = (nights × rate) + services → pay → room MAINTENANCE
10. Housekeeping: clean → mark available → next guest
11. Cancel: full refund if 24+ hours before checkIn
12. "This is Meeting Scheduler with multi-day ranges, room turnover, and services billing"
```

---

## 11. Comparison with Previous Systems

| Concept | Meeting Scheduler | BookMyShow | Hotel Management |
|---------|-------------------|------------|------------------|
| Resource | Room + TimeSlot (hours) | Seat + Show | Room + DateRange (days) |
| Overlap | max(start,start) < min(end,end) | N/A (seat lock) | Same — on dates |
| Lock | synchronized per room | AtomicReference CAS | synchronized per room |
| Duration | Hours (one day) | One event | Nights (multi-day) |
| After use | N/A | N/A | Housekeeping → MAINTENANCE → AVAILABLE |
| Services | N/A | N/A | Room services added to bill during stay |
| Bill | N/A | Seat prices | nights × rate + services |
| Cancel | Remove meeting | N/A | 24h refund policy |
| Status lifecycle | N/A | AVAILABLE → LOCKED → BOOKED | AVAILABLE → RESERVED → OCCUPIED → MAINTENANCE |
| New concepts | — | Seat lock TTL, CAS | Room turnover, housekeeping, services billing, cancellation policy |

### Project Structure
```
_17_HotelManagement/
├── entities/
│   ├── HotelManagementSystem.java  (orchestrator)
│   ├── Room.java                   (private lock, date overlap, book/cancel)
│   ├── Reservation.java            (state machine, services, getNights)
│   ├── Guest.java                  (reservation history)
│   ├── RoomService.java            (catalog: laundry, minibar, dining)
│   ├── Bill.java                   (roomCost + servicesCost)
│   └── HousekeepingLog.java        (room, task, staff, timestamp)
├── observer/
│   ├── HotelObserver.java
│   ├── HotelNotification.java
│   └── SMSHotelObserver.java
├── payment/
│   ├── PaymentModeStrategy.java
│   ├── PaymentResult.java
│   ├── CreditCardPayment.java
│   └── CashPayment.java
├── enums/
│   ├── RoomType.java              (STANDARD, DELUXE, FAMILY_SUITE)
│   ├── RoomStatus.java            (AVAILABLE, RESERVED, OCCUPIED, MAINTENANCE)
│   ├── ReservationStatus.java     (CONFIRMED, CHECKED_IN, CHECKED_OUT, CANCELLED)
│   └── HousekeepingTask.java      (CLEANED, INSPECTED, MAINTENANCE)
├── Main.java
└── HotelManagement_Design.md
```
