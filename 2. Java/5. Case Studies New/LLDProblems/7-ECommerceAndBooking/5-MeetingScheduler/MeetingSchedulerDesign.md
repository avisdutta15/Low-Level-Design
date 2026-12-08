# Meeting Scheduler — LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Domain Notes](#2-domain-notes)
- [3. Requirements](#3-requirements)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Builder Pattern](#6-builder-pattern)
- [7. Observer](#7-observer)
- [8. Composite Filter](#8-composite-filter)
- [9. Interaction Flows](#9-interaction-flows)
- [10. PlantUML Class Diagram](#10-plantuml-class-diagram)
- [11. Design Patterns](#11-design-patterns)
- [12. Concurrency](#12-concurrency)
- [13. Quick Reference — Interview Flow](#13-quick-reference--interview-flow)
- [14. Comparison with Previous Systems](#14-comparison-with-previous-systems)

---

## 1. Problem Statement

Design a meeting scheduler that allows users to book meeting rooms for specific time slots. Rooms have optional features (TV, whiteboard, AC, projector). The system prevents double-bookings, notifies participants, supports auto-finding rooms by requirements, modifying/cancelling meetings, and maintains meeting history — all in a thread-safe manner.

---

## 2. Domain Notes

```
A MeetingScheduler manages Rooms and schedules Meetings.
A Room has a name, capacity, a set of Features, and a list of Meetings (current bookings).
  Room owns a private lock object — all access to meetings list goes through synchronized(lock).
  Room.book() returns boolean (not exception) — Room reports, scheduler decides.
A Meeting links a Room, a TimeSlot, an organizer (User), and participants (Users).
A TimeSlot is an immutable value object with start and end time.
  Overlap: max(start1, start2) < min(end1, end2).
  Back-to-back meetings (9:00-10:00 and 10:00-11:00) don't conflict.
Booking is atomic — check availability + add meeting happens under one lock on the Room.
  Two threads booking the same room for overlapping times: only one wins.
  Different rooms lock independently — no contention across rooms.
Room search has two approaches:
  1. Inline stream filter — simple, for basic queries
  2. CompositeFilter — chainable RoomFilter objects, extensible without modifying scheduler
Auto-book: find rooms matching requirements, try each until one books successfully.
Modify: cancel old meeting + book new one. If new booking fails, rollback by re-adding old.
Notification fires on booking/cancel — observer pattern.
Meeting history is maintained for audit/display.
Rooms are built with RoomBuilder (fluent feature selection).
Bookings are requested via BookingRequest.Builder (fluent feature requirements).
```

---

## 3. Requirements

### Functional
1. Book a meeting room from start time to end time if available
2. Show room unavailability immediately if conflicting
3. Notify all participants of a booking or cancellation
4. Store history of all scheduled meetings
5. View available rooms for a time slot with optional capacity and feature filters
6. Auto-find and book a room matching requirements
7. Modify a meeting (cancel old + book new, rollback on failure)
8. Cancel a meeting (free the room slot)

### Non-Functional
1. Thread-safety: concurrent bookings without double-booking
2. Atomicity: check availability + reserve under one lock per room
3. Per-room locking: different rooms don't block each other
4. Extensibility: new filters, notification channels, features without modifying existing code

---

## 4. Core Entities (Top-Down)

```
MeetingScheduler (orchestrator)
  ├── Map<String, Room> rooms
  ├── Map<String, User> users
  ├── List<Meeting> meetingHistory
  ├── List<SchedulerObserver> observers
  │
  ├── Room (id, name, capacity, features, meetings list, private lock)
  │     built via RoomBuilder
  ├── User (id, name, email)
  ├── Meeting (id, room, timeSlot, organizer, participants)
  ├── TimeSlot (start, end — value object with overlaps())
  ├── Feature (enum: TV, WHITEBOARD, AC, PROJECTOR)
  └── BookingRequest (built via Builder — roomId, timeSlot, organizer, participants, required features)
```

---

## 5. Entity Details

### MeetingScheduler

| Field/Method | Description |
|---|---|
| `Map<String, Room> rooms` | ConcurrentHashMap — roomId → Room |
| `Map<String, User> users` | ConcurrentHashMap — userId → User |
| `List<Meeting> meetingHistory` | CopyOnWriteArrayList — all booked meetings |
| `List<SchedulerObserver> observers` | CopyOnWriteArrayList |
| `addRoom(Room)` | Register a room |
| `addUser(User)` | Register a user |
| `bookMeeting(BookingRequest) → Meeting` | Validate → room.book() → history → notify |
| `autoBook(timeSlot, minCapacity, features, organizerId, participantIds) → Meeting` | Find matching rooms → try each until one books |
| `cancelMeeting(meetingId)` | room.cancel() → notify |
| `modifyMeeting(meetingId, newRequest) → Meeting` | Cancel old → book new → rollback if fails |
| `getAvailableRooms(timeSlot, minCapacity, features)` | Inline stream filter |
| `getAvailableRooms(RoomFilter)` | Composite filter — extensible |
| `subscribe(observer)` / `unsubscribe(observer)` | Observer management |

### Room

| Field/Method | Description |
|---|---|
| `String id` | Room identifier |
| `String name` | e.g., "Conference Room A" |
| `int capacity` | Max people |
| `Set<Feature> features` | Immutable set — what the room has |
| `List<Meeting> meetings` | ArrayList — current bookings, guarded by private lock |
| `Object lock` | Private lock object — all methods synchronize on this |
| `hasFeatures(Set<Feature>) → boolean` | Check if room has all required features |
| `isAvailable(TimeSlot) → boolean` | synchronized(lock) — no overlap with any existing meeting |
| `book(Meeting) → boolean` | synchronized(lock) — check + add atomically, return false if conflict |
| `cancel(meetingId) → boolean` | synchronized(lock) — remove meeting by id |
| `getMeetings() → List<Meeting>` | synchronized(lock) — defensive copy (snapshot, not live reference) |

### User

| Field/Method | Description |
|---|---|
| `String id` | User identifier |
| `String name` | Name |
| `String email` | Email for notifications |

### Meeting

| Field/Method | Description |
|---|---|
| `String id` | UUID |
| `Room room` | Which room |
| `TimeSlot timeSlot` | When |
| `User organizer` | Who booked it |
| `List<User> participants` | Immutable list — who's invited |

### TimeSlot (value object)

| Field/Method | Description |
|---|---|
| `LocalDateTime start` | Start time |
| `LocalDateTime end` | End time (validated: must be after start) |
| `overlaps(TimeSlot) → boolean` | max(start1, start2) < min(end1, end2) |
| `toString()` | Formatted as "HH:mm - HH:mm" |

### Feature (enum)
```
TV, WHITEBOARD, AC, PROJECTOR
```

---

## 6. Builder Pattern

### RoomBuilder — fluent room creation

```java
Room room = new RoomBuilder("R1", "Huddle Room", 4)
    .withTV()
    .withWhiteboard()
    .build();
```

### BookingRequest.Builder — fluent booking with feature requirements

```java
BookingRequest request = new BookingRequest.Builder(
        "R1", today.plusHours(9), today.plusHours(10),
        "alice", List.of("bob", "charlie"))
    .withTV()
    .withWhiteboard()
    .build();
```

The scheduler validates: does the room have the required features before booking.

---

## 7. Observer

```
SchedulerObserver (interface)
├── onEvent(SchedulerEventData data)

SchedulerEventData
├── SchedulerEvent event         — MEETING_BOOKED, MEETING_CANCELLED
├── String meetingId
├── String roomName
├── String organizerName
├── List<String> participantNames
├── TimeSlot timeSlot

SchedulerEvent (enum)
├── MEETING_BOOKED
├── MEETING_CANCELLED

Concrete:
├── EmailNotificationObserver  — prints notification for all participants

MeetingScheduler (as subject):
├── CopyOnWriteArrayList<SchedulerObserver> observers
├── subscribe(observer)
├── unsubscribe(observer)
├── notifyObservers(data) — called in bookMeeting, cancelMeeting
```

---

## 8. Composite Filter

Two approaches coexist — inline for simple queries, composite for extensible filtering.

### Inline (in MeetingScheduler)
```java
scheduler.getAvailableRooms(timeSlot, 4, Set.of(Feature.TV));
```

### Composite — chainable filters

```java
// Interface — each filter takes a list and returns a narrowed list
public interface RoomFilter {
    List<Room> filter(List<Room> rooms);
}

// Concrete filters — each checks one criterion
public class AvailabilityFilter implements RoomFilter {
    private final TimeSlot timeSlot;
    public AvailabilityFilter(TimeSlot timeSlot) { this.timeSlot = timeSlot; }

    public List<Room> filter(List<Room> rooms) {
        List<Room> result = new ArrayList<>();
        for (Room r : rooms) {
            if (r.isAvailable(timeSlot)) result.add(r);
        }
        return result;
    }
}

public class CapacityFilter implements RoomFilter {
    private final int minCapacity;
    public CapacityFilter(int minCapacity) { this.minCapacity = minCapacity; }

    public List<Room> filter(List<Room> rooms) {
        List<Room> result = new ArrayList<>();
        for (Room r : rooms) {
            if (r.getCapacity() >= minCapacity) result.add(r);
        }
        return result;
    }
}

public class FeatureFilter implements RoomFilter {
    private final Set<Feature> required;
    public FeatureFilter(Set<Feature> required) { this.required = required; }

    public List<Room> filter(List<Room> rooms) {
        List<Room> result = new ArrayList<>();
        for (Room r : rooms) {
            if (r.hasFeatures(required)) result.add(r);
        }
        return result;
    }
}

// CompositeFilter — chains multiple filters, each narrows the list
public class CompositeFilter implements RoomFilter {
    private final List<RoomFilter> filters = new ArrayList<>();

    public CompositeFilter add(RoomFilter filter) {
        filters.add(filter);
        return this; // fluent
    }

    public List<Room> filter(List<Room> rooms) {
        List<Room> result = rooms;
        for (RoomFilter f : filters) {
            result = f.filter(result);
        }
        return result;
    }
}
```

Usage:
```java
CompositeFilter filter = new CompositeFilter()
    .add(new AvailabilityFilter(timeSlot))
    .add(new CapacityFilter(4))
    .add(new FeatureFilter(Set.of(Feature.TV, Feature.WHITEBOARD)));
List<Room> matching = scheduler.getAvailableRooms(filter);
```

Adding a new filter (e.g., `FloorFilter`, `SeatingArrangementFilter`) is a new class — zero changes to existing code.

---

## 9. Interaction Flows

### Book Meeting
```
1. Validate room exists, organizer exists, all participants exist
2. Validate room has required features → room.hasFeatures(requiredFeatures)
3. Create Meeting object
4. room.book(meeting) — synchronized, returns false if conflict
5. If false → throw "Room not available"
6. Add to meetingHistory
7. notifyObservers(MEETING_BOOKED)
8. Return Meeting
```

```java
public Meeting bookMeeting(BookingRequest request) {
    Room room = rooms.get(request.getRoomId());
    if (room == null) throw new RuntimeException("Room not found: " + request.getRoomId());

    User organizer = users.get(request.getOrganizerId());
    if (organizer == null) throw new RuntimeException("Organizer not found");

    if (!room.hasFeatures(request.getRequiredFeatures()))
        throw new RuntimeException("Room missing features");

    List<User> participants = new ArrayList<>();
    for (String id : request.getParticipantIds()) {
        User u = users.get(id);
        if (u == null) throw new RuntimeException("User not found: " + id);
        participants.add(u);
    }

    Meeting meeting = new Meeting(room, request.getTimeSlot(), organizer, participants);
    if (!room.book(meeting))  // atomic check + add inside synchronized(lock)
        throw new RuntimeException("Room not available for " + request.getTimeSlot());

    meetingHistory.add(meeting);
    notifyObservers(new SchedulerEventData(SchedulerEvent.MEETING_BOOKED, ...));
    return meeting;
}
```

Room.book() — the atomic core:
```java
public boolean book(Meeting meeting) {
    synchronized (lock) {
        for (Meeting m : meetings) {
            if (m.getTimeSlot().overlaps(meeting.getTimeSlot())) return false;
        }
        meetings.add(meeting);
        return true;
    }
}
```

### Auto-Book (find room automatically)
```
1. getAvailableRooms(timeSlot, minCapacity, requiredFeatures)
2. If empty → throw "No rooms available"
3. For each available room:
   a. Build BookingRequest for this room
   b. Try bookMeeting(request)
   c. If success → return meeting
   d. If fails (room got taken by another thread) → try next
4. If all fail → throw "All matching rooms got booked"
```

### Cancel Meeting
```
1. Find meeting in meetingHistory
2. room.cancel(meetingId) — synchronized, removes from meetings list
3. notifyObservers(MEETING_CANCELLED)
```

```java
public void cancelMeeting(String meetingId) {
    Meeting meeting = meetingHistory.stream()
            .filter(m -> m.getId().equals(meetingId))
            .findFirst()
            .orElseThrow(() -> new RuntimeException("Meeting not found"));

    boolean removed = meeting.getRoom().cancel(meetingId);
    if (!removed) throw new RuntimeException("Meeting not found in room");

    notifyObservers(new SchedulerEventData(SchedulerEvent.MEETING_CANCELLED, ...));
}
```

Room.cancel():
```java
public boolean cancel(String meetingId) {
    synchronized (lock) {
        for (int i = 0; i < meetings.size(); i++) {
            if (meetings.get(i).getId().equals(meetingId)) {
                meetings.remove(i);
                return true;
            }
        }
    }
    return false;
}
```

### Modify Meeting
```
1. Find existing meeting in history
2. Cancel old: room.cancel(meetingId) + remove from history
3. Try bookMeeting(newRequest)
4. If success → return new meeting
5. If fails → rollback: room.book(existingMeeting) + re-add to history
   Throw "Modify failed, original preserved"
```

```java
public Meeting modifyMeeting(String meetingId, BookingRequest newRequest) {
    // Find existing
    Meeting existing = null;
    for (Meeting m : meetingHistory) {
        if (m.getId().equals(meetingId)) { existing = m; break; }
    }
    if (existing == null) throw new RuntimeException("Meeting not found");

    // Cancel old
    Room oldRoom = existing.getRoom();
    oldRoom.cancel(meetingId);
    meetingHistory.remove(existing);

    // Book new — rollback if fails
    try {
        return bookMeeting(newRequest);
    } catch (RuntimeException e) {
        oldRoom.book(existing);        // re-add old meeting
        meetingHistory.add(existing);   // restore history
        throw new RuntimeException("Modify failed, original preserved: " + e.getMessage());
    }
}
```

### Overlap Detection
```
max(start1, start2) < min(end1, end2) → overlaps

|------|              |------|
   |------|    →  overlaps (maxStart < minEnd)

|------|              
          |------|    →  no overlap (maxStart >= minEnd, back-to-back OK)
```

---

## 10. PlantUML Class Diagram

```plantuml
@startuml
skinparam classAttributeIconSize 0

class MeetingScheduler {
    - rooms : ConcurrentHashMap<String, Room>
    - users : ConcurrentHashMap<String, User>
    - meetingHistory : CopyOnWriteArrayList<Meeting>
    - observers : CopyOnWriteArrayList<SchedulerObserver>
    + bookMeeting(BookingRequest) : Meeting
    + autoBook(timeSlot, capacity, features, orgId, partIds) : Meeting
    + cancelMeeting(meetingId)
    + modifyMeeting(meetingId, newRequest) : Meeting
    + getAvailableRooms(timeSlot, capacity, features) : List<Room>
    + getAvailableRooms(RoomFilter) : List<Room>
    + subscribe(SchedulerObserver)
    + unsubscribe(SchedulerObserver)
}

class Room {
    - id : String
    - name : String
    - capacity : int
    - features : Set<Feature>
    - meetings : ArrayList<Meeting>
    - lock : Object
    + hasFeatures(Set<Feature>) : boolean
    + isAvailable(TimeSlot) : boolean
    + book(Meeting) : boolean
    + cancel(meetingId) : boolean
    + getMeetings() : List<Meeting>
}

class RoomBuilder {
    + withTV() : RoomBuilder
    + withWhiteboard() : RoomBuilder
    + withAC() : RoomBuilder
    + withProjector() : RoomBuilder
    + build() : Room
}

class User {
    - id : String
    - name : String
    - email : String
}

class Meeting {
    - id : String
    - room : Room
    - timeSlot : TimeSlot
    - organizer : User
    - participants : List<User>
}

class TimeSlot {
    - start : LocalDateTime
    - end : LocalDateTime
    + overlaps(TimeSlot) : boolean
}

class BookingRequest {
    - roomId : String
    - timeSlot : TimeSlot
    - organizerId : String
    - participantIds : List<String>
    - requiredFeatures : Set<Feature>
}

class BookingRequestBuilder {
    + withTV() : Builder
    + withWhiteboard() : Builder
    + withAC() : Builder
    + withProjector() : Builder
    + build() : BookingRequest
}

enum Feature {
    TV
    WHITEBOARD
    AC
    PROJECTOR
}

enum SchedulerEvent {
    MEETING_BOOKED
    MEETING_CANCELLED
}

interface SchedulerObserver {
    + onEvent(SchedulerEventData)
}
class EmailNotificationObserver implements SchedulerObserver

class SchedulerEventData {
    - event : SchedulerEvent
    - meetingId : String
    - roomName : String
    - organizerName : String
    - participantNames : List<String>
    - timeSlot : TimeSlot
}

interface RoomFilter {
    + filter(List<Room>) : List<Room>
}
class AvailabilityFilter implements RoomFilter
class CapacityFilter implements RoomFilter
class FeatureFilter implements RoomFilter
class CompositeFilter implements RoomFilter {
    + add(RoomFilter) : CompositeFilter
}

MeetingScheduler --> Room : manages
MeetingScheduler --> User : manages
MeetingScheduler --> Meeting : tracks history
MeetingScheduler --> SchedulerObserver : notifies
Room --> Meeting : contains bookings
Meeting --> TimeSlot : has
Meeting --> User : organizer + participants
RoomBuilder ..> Room : creates
BookingRequestBuilder ..> BookingRequest : creates
CompositeFilter --> RoomFilter : chains

@enduml
```

---

## 11. Design Patterns

| Pattern | Where | Why |
|---------|-------|-----|
| **Builder** | RoomBuilder, BookingRequest.Builder | Fluent room creation and booking with optional features |
| **Observer** | SchedulerObserver, subscribe/unsubscribe | Decouple notification from booking logic |
| **Composite** | CompositeFilter chains RoomFilters | Extensible room filtering without modifying scheduler |
| **Strategy** | RoomFilter interface (each filter is a strategy) | Pluggable filter logic |
| **Value Object** | TimeSlot (immutable, equality by value) | Clean overlap logic, safe to pass around |

---

## 12. Concurrency

| Component | Mechanism | Why |
|---|---|---|
| Room.book() | `synchronized(lock)` — private lock object | Atomic check + reserve per room |
| Room.cancel() | `synchronized(lock)` | Safe removal from meetings list |
| Room.isAvailable() | `synchronized(lock)` | Consistent read of meetings list |
| Room.getMeetings() | `synchronized(lock)` + defensive copy | Returns snapshot, not live reference |
| rooms, users | ConcurrentHashMap | Thread-safe registration |
| meetingHistory | CopyOnWriteArrayList | Append-only audit log |
| observers | CopyOnWriteArrayList | Safe iteration during notification |

### Why private lock object instead of synchronized(this)?
- `synchronized(this)` — any code with a Room reference can lock on it, risk of external interference
- `synchronized(lock)` — only Room's own methods can acquire it, no interference possible
- Same principle as `synchronized(MyClass.class)` vs `synchronized(LOCK)` in singleton

### Why per-room locking, not global lock?
- Only one room is contended per booking
- Locking at the scheduler level would serialize all bookings across all rooms
- Per-room locking allows parallel bookings on different rooms

### Why ArrayList (not ConcurrentList) for meetings?
- All access goes through `synchronized(lock)` methods — the lock protects the ArrayList
- No thread can read or write without holding the Room's lock
- Plain ArrayList is safe here and faster than CopyOnWriteArrayList (no copy overhead)

### Modify meeting — rollback pattern
- Cancel old + book new is not atomic across two rooms
- If new booking fails, rollback by re-adding old meeting
- Small window where old meeting is gone but new isn't yet — acceptable for in-memory system
- For stricter atomicity (cross-room), use ordered locking on both rooms

---

## 13. Quick Reference — Interview Flow

```
1. State problem → "Meeting scheduler with rooms, time slots, features, conflict detection"
2. Entities → MeetingScheduler, Room, User, Meeting, TimeSlot, Feature
3. TimeSlot → value object, overlap: max(start1,start2) < min(end1,end2)
4. Room → private lock, book() returns boolean, isAvailable/cancel all synchronized
5. Builder → RoomBuilder for rooms, BookingRequest.Builder for bookings
6. Book → validate features → synchronized(lock) { check overlap + add }
7. Auto-book → find matching rooms → try each until one succeeds
8. Modify → cancel old + book new + rollback on failure
9. Available rooms → inline stream filter + CompositeFilter (extensible)
10. Observer → notify participants on book/cancel
11. Concurrency → per-room private lock, ConcurrentHashMap, CopyOnWriteArrayList
```

---

## 14. Comparison with Previous Systems

| Concept | Parking Lot | Library | Inventory | Restaurant | Meeting Scheduler |
|---------|-------------|---------|-----------|------------|-------------------|
| Resource | ParkingSpot | Book copies | StockEntry | Table | Room + TimeSlot |
| Allocation | CAS on boolean | CAS on int | CAS on int | Table status | synchronized on Room |
| Conflict | Spot occupied | No copies | Insufficient stock | Table occupied | Time overlap |
| Builder | N/A | N/A | N/A | N/A | RoomBuilder, BookingRequest.Builder |
| Composite | N/A | N/A | N/A | N/A | CompositeFilter for room search |
| Observer | Dashboard | Notifications | Alerts | Kitchen→Waiter | Email notifications |
| Decorator | N/A | N/A | N/A | Bill | N/A |
| Modify/Cancel | N/A | N/A | N/A | N/A | Cancel + rebook with rollback |
| New concepts | CAS | Two-phase CAS | Ordered locking | Producer-consumer | Interval overlap, per-room lock, builder, composite filter, modify with rollback |

### Project Structure
```
_6_MeetingSchedular/
├── entities/
│   ├── MeetingScheduler.java  (bookMeeting, autoBook, cancel, modify)
│   ├── Room.java              (private lock, book/cancel/isAvailable)
│   ├── RoomBuilder.java       (fluent: withTV().withAC().build())
│   ├── Meeting.java
│   ├── TimeSlot.java          (value object with overlaps())
│   ├── BookingRequest.java    (Builder with feature requirements)
│   └── User.java
├── filter/
│   ├── RoomFilter.java        (interface)
│   ├── AvailabilityFilter.java
│   ├── CapacityFilter.java
│   ├── FeatureFilter.java
│   └── CompositeFilter.java   (chains filters)
├── observer/
│   ├── SchedulerObserver.java
│   ├── SchedulerEventData.java
│   └── EmailNotificationObserver.java
├── enums/
│   ├── Feature.java           (TV, WHITEBOARD, AC, PROJECTOR)
│   └── SchedulerEvent.java    (MEETING_BOOKED, MEETING_CANCELLED)
├── Main.java
└── MeetingScheduler_Design.md
```
