# Course Registration System -- LLD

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
A CourseRegistrationSystem manages Students, Courses, and Registrations.
A Course has a code, name, instructor, and maximum enrollment capacity.
  Enrollment is tracked via AtomicInteger for lock-free CAS registration.
A Student has an id, name, email, and a set of registered course codes.
A Registration is the binding entity -- links a Student to a Course with a timestamp.
  Same pattern as BorrowSlip (Library), Ticket (ParkingLot), Reservation (Hotel).

Registration flow:
  1. Validate student and course exist
  2. Check student not already registered (idempotent via Set)
  3. CAS: course.tryEnroll() -- AtomicInteger decrement if seats > 0
  4. Add to student's registered courses + create Registration record
  5. Notify observers (REGISTERED)

Drop flow:
  1. Validate student is registered for the course
  2. Remove from student's registered courses
  3. course.dropEnrollment() -- AtomicInteger increment (release seat)
  4. Notify observers (DROPPED)

Search: CourseSearchService with SearchCriteria (code, name, instructor, availableOnly).
  Same filter-chain pattern as Library's BookSearchService.

Observer: RegistrationObserver notified on REGISTERED, DROPPED, COURSE_FULL.
  CopyOnWriteArrayList for safe iteration.

Concurrency:
  AtomicInteger on Course.availableSeats for lock-free enrollment.
  ConcurrentHashMap.newKeySet() for student's registered courses (safe concurrent add/remove).
  ConcurrentHashMap for all entity maps.
  CopyOnWriteArrayList for observers and registration history.
```

---

## 2. Requirements

### Functional
1. Register students and create courses with enrollment capacity
2. Students register for courses (prevented if full)
3. Students drop courses (frees a seat)
4. Search courses by code, name, instructor, or availability
5. View a student's registered courses
6. Prevent duplicate registration (same student + same course)
7. Notify on registration, drop, and course-full events

### Non-Functional
1. Thread-safe -- concurrent registrations don't over-enroll
2. Lock-free enrollment via CAS (AtomicInteger)
3. Idempotent -- re-registering for same course is a no-op
4. Extensible -- new search filters, notification channels

---

## 3. Core Entities (Top-Down)

```
CourseRegistrationSystem (orchestrator)
  |-- Map<String, Student> students           (ConcurrentHashMap)
  |-- Map<String, Course> courses             (ConcurrentHashMap)
  |-- List<Registration> registrationHistory  (CopyOnWriteArrayList)
  |-- CourseSearchService                     (filter-chain search)
  |-- List<RegistrationObserver> observers    (CopyOnWriteArrayList)
  |
  |-- Student (id, name, email, registeredCourses: Set<String>)
  |-- Course (code, name, instructor, maxCapacity, availableSeats: AtomicInteger)
  |-- Registration (id, studentId, courseCode, timestamp)
  +-- SearchCriteria (code, name, instructor, availableOnly -- fluent setters)
```

---

## 4. Entity Details

### Course
| Field/Method | Description |
|---|---|
| `String code` | Unique course code (e.g., "CS101") |
| `String name` | Course name |
| `String instructor` | Instructor name |
| `int maxCapacity` | Maximum enrollment |
| `AtomicInteger availableSeats` | Starts at maxCapacity, CAS for enroll/drop |
| `tryEnroll() -> boolean` | CAS loop: decrement if > 0, return true; else false |
| `dropEnrollment()` | Atomic increment (release seat) |
| `getEnrolledCount()` | maxCapacity - availableSeats |
| `isFull()` | availableSeats == 0 |

### Student
| Field/Method | Description |
|---|---|
| `String id` | Unique student ID |
| `String name` | Student name |
| `String email` | Contact email |
| `Set<String> registeredCourses` | ConcurrentHashMap.newKeySet() -- course codes |
| `isRegisteredFor(courseCode)` | Check membership |

### Registration (binding entity)
| Field/Method | Description |
|---|---|
| `String id` | UUID |
| `String studentId` | Who registered |
| `String courseCode` | Which course |
| `LocalDateTime timestamp` | When |

---

## 5. Interaction Flows

### Register for Course
```
1. Validate student and course exist
2. if student.isRegisteredFor(courseCode) -> throw "Already registered"
3. CAS: course.tryEnroll()
   -- if false -> throw "Course is full" + notify(COURSE_FULL)
4. student.registeredCourses.add(courseCode)
5. Create Registration, add to history
6. notify(REGISTERED)
```

### Drop Course
```
1. Validate student and course exist
2. if !student.isRegisteredFor(courseCode) -> throw "Not registered"
3. student.registeredCourses.remove(courseCode)
4. course.dropEnrollment() -- atomic increment
5. notify(DROPPED)
```

### Search Courses
```
Stream over all courses:
  - code: partial match, case-insensitive
  - name: partial match, case-insensitive
  - instructor: partial match, case-insensitive
  - availableOnly: filter where availableSeats > 0
  Null fields = match-all
```

---

## 6. Design Patterns

| Pattern | Where | Why |
|---|---|---|
| **CAS** | Course.tryEnroll() via AtomicInteger | Lock-free enrollment, no over-booking |
| **Observer** | RegistrationObserver | Decouple notifications from registration logic |
| **Filter/Criteria** | CourseSearchService + SearchCriteria | Composable search, null = match-all |
| **Facade** | CourseRegistrationSystem | Single entry point for all operations |

---

## 7. Concurrency

| Component | Mechanism | Why |
|---|---|---|
| `Course.availableSeats` | AtomicInteger CAS | Lock-free enrollment, only one thread wins last seat |
| `Student.registeredCourses` | ConcurrentHashMap.newKeySet() | Thread-safe add/remove/contains |
| students, courses maps | ConcurrentHashMap | Thread-safe registry |
| registrationHistory | CopyOnWriteArrayList | Append-only, safe iteration |
| observers | CopyOnWriteArrayList | Safe iteration during notification |

```
Race scenario:
  Thread A: register("alice", "CS101") -- last seat
  Thread B: register("bob", "CS101")   -- last seat

  Thread A: course.tryEnroll() -> CAS(1, 0) -> SUCCESS (seat 1->0)
  Thread B: course.tryEnroll() -> CAS(0, -1) -> FAIL (0 < 1, rejected)
  
  Exactly one wins. No over-enrollment.
```

### Project Structure
```
courseregistrationsystem/
|-- entities/
|   |-- Course.java               (code, name, instructor, AtomicInteger seats)
|   |-- Student.java              (id, name, email, registered courses Set)
|   |-- Registration.java         (binding entity: student + course + timestamp)
|   +-- CourseRegistrationSystem.java  (orchestrator)
|-- search/
|   |-- SearchCriteria.java       (fluent setters, null = match-all)
|   +-- CourseSearchService.java  (stream filter chain)
|-- observer/
|   |-- RegistrationObserver.java (interface)
|   +-- ConsoleNotifier.java      (prints events)
|-- enums/
|   +-- RegistrationEvent.java    (REGISTERED, DROPPED, COURSE_FULL)
|-- Main.java
+-- CourseRegistrationSystemDesign.md
```
