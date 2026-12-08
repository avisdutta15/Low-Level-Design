# Google Calendar — LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Domain Notes](#2-domain-notes)
- [3. Class Interaction Map](#3-class-interaction-map)
- [4. Requirements](#4-requirements)
- [5. Core Entities (Top-Down)](#5-core-entities-top-down)
- [6. Entity Details](#6-entity-details)
- [7. Builder Pattern](#7-builder-pattern)
- [8. Observer](#8-observer)
- [9. Interaction Flows](#9-interaction-flows)
- [10. Design Patterns](#10-design-patterns)
- [11. Concurrency](#11-concurrency)
- [12. Quick Reference — Interview Flow](#12-quick-reference--interview-flow)
- [13. Comparison: Meeting Scheduler vs Google Calendar](#13-comparison-meeting-scheduler-vs-google-calendar)

---

## 1. Problem Statement

Extend the Meeting Scheduler to design a Google Calendar-like system. Each user has a personal calendar. Events can span multiple calendars, rooms are optional, invitees RSVP, recurring events generate occurrences, and free/busy queries find available time slots across users.

---

## 2. Domain Notes

```
Each User has a personal Calendar (created on registration).
A Calendar holds Events — per user's schedule, guarded by a private lock.
An Event has a TimeSlot, organizer, list of Invitees with RSVP, optional room, recurrence rule, and visibility.
Creating an event adds it to the organizer's calendar (with conflict check) AND each invitee's calendar (no conflict check).
  Organizer conflict → event creation fails.
  Invitee conflict → event still added (invitee decides via RSVP).
Invitees RSVP: PENDING → ACCEPTED / DECLINED / TENTATIVE.
  DECLINED → event removed from invitee's calendar.
Visibility: BUSY (causes conflicts), FREE (no conflicts), PRIVATE (hidden details).
  FREE events don't block the time slot — you can create another BUSY event at the same time.
Recurring events use RecurrenceRule (DAILY/WEEKLY/MONTHLY) to generate TimeSlot occurrences.
Free/Busy query: collect busy slots across users → merge overlapping → find gaps >= requested duration.
Rooms are optional — reuse from Meeting Scheduler when needed.
Only the organizer can cancel an event. Cancel removes from all calendars.
```

---

## 3. Class Interaction Map

```
                    ┌─────────────────────┐
                    │   CalendarSystem     │ ← Top-level orchestrator
                    │                     │
                    │ users: Map<User>     │
                    │ calendars: Map<Cal>  │
                    │ allEvents: Map<Event>│
                    │ observers: List<Obs> │
                    └──────┬──────────────┘
                           │
          ┌────────────────┼────────────────┬──────────────────┐
          │                │                │                  │
          ▼                ▼                ▼                  ▼
   ┌─────────────┐  ┌───────────┐  ┌──────────────┐  ┌─────────────────┐
   │  Calendar    │  │   User    │  │   Event      │  │ CalendarObserver │
   │ (per user)   │  │           │  │              │  │  (interface)     │
   │              │  │ id        │  │ id           │  ├─────────────────┤
   │ userId       │  │ name      │  │ title        │  │ EmailCalendar   │
   │ events: List │  │ email     │  │ timeSlot ────┼──┼──► TimeSlot     │
   │ lock: Object │  └───────────┘  │ organizer ───┘  │                 │
   │              │                 │ invitees ────┼──► List<Invitee>   │
   │ addEvent()   │                 │ roomId       │                    │
   │ addEventFor  │                 │ recurrence ──┼──► RecurrenceRule  │
   │   Invitee()  │                 │ visibility   │                    │
   │ removeEvent()│                 └──────────────┘                    │
   │ isAvailable()│                                                     │
   │ getBusySlots │                                                     │
   └──────────────┘                                                     │


RELATIONSHIPS:

CalendarSystem ──creates──► Calendar        (one per user, on addUser)
CalendarSystem ──creates──► Event           (on createEvent)
CalendarSystem ──notifies─► CalendarObserver (on create/cancel/RSVP)

Calendar ──contains──► List<Event>          (per user's schedule)
Calendar ──uses─────► TimeSlot.overlaps()   (for conflict detection)

Event ──has──► TimeSlot                     (when)
Event ──has──► User                         (organizer)
Event ──has──► List<Invitee>             


---

## 4. PlantUML Class Diagram

```plantuml
@startuml
skinparam classAttributeIconSize 0

class CalendarSystem {
    - users : ConcurrentHashMap
    - calendars : ConcurrentHashMap
    - allEvents : ConcurrentHashMap
    - observers : CopyOnWriteArrayList
    + addUser(User)
    + createEvent(CreateEventRequest) : Event
    + respondToInvite(eventId, userId, status)
    + cancelEvent(eventId, organizerId)
    + findFreeSlots(userIds, range, duration) : List<TimeSlot>
    + getFreeBusy(userId, range) : List<TimeSlot>
}

class Calendar {
    - userId : String
    - events : ArrayList
    - lock : Object
    + addEvent(Event) : boolean
    + removeEvent(eventId) : boolean
    + isAvailable(TimeSlot) : boolean
    + getBusySlots(range) : List<TimeSlot>
}

class User {
    - id : String
    - name : String
    - email : String
}

class Event {
    - id : String
    - title : String
    - timeSlot : TimeSlot
    - organizer : User
    - invitees : List<Invitee>
    - roomId : String
    - recurrence : RecurrenceRule
    - visibility : EventVisibility
}

class Invitee {
    - user : User
    - status : RSVPStatus
}

class TimeSlot {
    - start : LocalDateTime
    - end : LocalDateTime
    + overlaps(TimeSlot) : boolean
}

class RecurrenceRule {
    - type : RecurrenceType
    - interval : int
    - endDate : LocalDate
    + generateOccurrences(base, start, end) : List<TimeSlot>
}

class CreateEventRequest {
    - title : String
    - timeSlot : TimeSlot
    - organizerId : String
    - inviteeIds : List<String>
    - roomId : String
    - recurrence : RecurrenceRule
    - visibility : EventVisibility
}

interface CalendarObserver {
    + onEvent(CalendarEventData)
}
class EmailCalendarObserver implements CalendarObserver

enum RSVPStatus {
    PENDING
    ACCEPTED
    DECLINED
    TENTATIVE
}

enum EventVisibility {
    BUSY
    FREE
    PRIVATE
}

enum RecurrenceType {
    DAILY
    WEEKLY
    MONTHLY
}

CalendarSystem --> Calendar : manages (per user)
CalendarSystem --> User : manages
CalendarSystem --> Event : tracks
CalendarSystem --> CalendarObserver : notifies
Calendar --> Event : contains
Event --> TimeSlot : has
Event --> Invitee : has
Event --> RecurrenceRule : optional
Invitee --> User : wraps

@enduml
```
