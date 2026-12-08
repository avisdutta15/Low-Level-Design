# Management Systems -- Interview Revision Notes

Quick-reference patterns, approaches, and concurrency techniques extracted from:
ParkingLot, InventoryManagement, LibraryManagement, RestaurantManagement (V1/V2),
HotelManagement, TaskManagement (V1/V2).

---

## Table of Contents

- [1. The Orchestrator/Facade -- Every System's Skeleton](#1-the-orchestratorfacade----every-systems-skeleton)
- [2. Booking/Reservation -- Escalating Complexity](#2-bookingreservation----escalating-complexity)
- [3. Inventory/Stock -- CAS Loop Pattern](#3-inventorystock----cas-loop-pattern)
- [4. Payment -- Strategy + Idempotency](#4-payment----strategy--idempotency)
- [5. Observer -- The Universal Notification Pattern](#5-observer----the-universal-notification-pattern)
- [6. Async Observer Decorator](#6-async-observer-decorator)
- [7. Decorator -- Stackable Billing](#7-decorator----stackable-billing)
- [8. Search/Filtering -- Stream Pipeline](#8-searchfiltering----stream-pipeline)
- [9. Producer-Consumer -- Kitchen Pipeline](#9-producer-consumer----kitchen-pipeline)
- [10. State Machines via Enums](#10-state-machines-via-enums)
- [11. Composite -- Parent-Child Tasks](#11-composite----parent-child-tasks)
- [12. Concurrency Escalation Ladder](#12-concurrency-escalation-ladder)
- [13. Binding Entity Pattern (Receipt/Slip)](#13-binding-entity-pattern-receiptslip)
- [14. Version Progression Pattern](#14-version-progression-pattern)
- [15. Cross-Problem Pattern Matrix](#15-cross-problem-pattern-matrix)
- [16. Concurrency Toolkit Summary](#16-concurrency-toolkit-summary)
- [17. Interview Approach (5-minute plan)](#17-interview-approach-5-minute-plan)

---

## 1. The Orchestrator/Facade -- Every System's Skeleton

Every management system has the same structural backbone:

```java
public class XxxManagementSystem {
    // Entity maps -- always ConcurrentHashMap
    private final Map<String, Room> rooms = new ConcurrentHashMap<>();
    private final Map<String, Guest> guests = new ConcurrentHashMap<>();
    private final Map<String, Reservation> reservations = new ConcurrentHashMap<>();

    // Observer list -- always CopyOnWriteArrayList
    private final List<XxxObserver> observers = new CopyOnWriteArrayList<>();

    // Pluggable strategies -- injected
    private final PricingStrategy pricingStrategy;
    private final PaymentProcessor paymentProcessor;

    // Public API -- coordinates entities
    public Reservation book(...) { ... }
    public void cancel(...) { ... }
    public Bill checkout(...) { ... }
}
```

This exact skeleton repeats in ParkingLot, Library, Inventory, Hotel, Restaurant (Branch), and TaskManagement.

---

## 2. Booking/Reservation -- Escalating Complexity

Three levels of reservation across this category:

### Level 1: Boolean spot (ParkingLot)

```java
// CAS on AtomicBoolean -- simplest possible reservation
public boolean tryOccupy(Vehicle vehicle) {
    if (isOccupied.compareAndSet(false, true)) {
        this.vehicle = vehicle;
        return true;
    }
    return false;  // someone else got it
}
```

No dates. No overlap check. Just "is it free or not?"

### Level 2: Single-time reservation (Restaurant)

```java
// synchronized -- prevent double-reservation on same table
public synchronized void reserveTable(Customer customer, String tableId, LocalDateTime dateTime) {
    Table table = tables.get(tableId);
    if (table.getStatus() != TableStatus.AVAILABLE) {
        throw new RuntimeException("Table not available");
    }
    table.setStatus(TableStatus.RESERVED);
    // create reservation...
}
```

One reservation per table at a time. No date-range overlap.

### Level 3: Date-range booking with overlap (Hotel)

```java
// Per-room private lock -- atomic overlap check + add
public boolean book(Reservation newRes) {
    synchronized (lock) {
        for (Reservation existing : reservations) {
            if (existing.getStatus() == ReservationStatus.CANCELLED) continue;
            // Overlap formula: max(start1, start2) < min(end1, end2)
            LocalDate overlapStart = max(newRes.getCheckIn(), existing.getCheckIn());
            LocalDate overlapEnd = min(newRes.getCheckOut(), existing.getCheckOut());
            if (overlapStart.isBefore(overlapEnd)) return false;  // overlap!
        }
        reservations.add(newRes);
        return true;
    }
}
```

The overlap formula `max(start1,start2).isBefore(min(end1,end2))` appears in Hotel and Meeting Scheduler.

---

## 3. Inventory/Stock -- CAS Loop Pattern

The same CAS loop appears in ParkingLot (spots), Library (book copies), Inventory (warehouse stock):

```java
// AtomicInteger CAS loop -- reject if insufficient
public boolean tryRemove(int quantity) {
    while (true) {
        int current = stock.get();
        if (current < quantity) return false;              // not enough
        if (stock.compareAndSet(current, current - quantity)) {
            return true;                                    // won the race
        }
        // CAS failed: another thread changed it. Retry.
    }
}
```

### Two-phase CAS with compensation (Library borrow)

When you need to atomically modify TWO resources:

```java
public BorrowSlip borrow(String memberId, String isbn) {
    // Phase 1: increment member borrow count (cheaper resource first)
    if (!member.incrementBorrowCount(maxBorrowCount)) {
        throw new RuntimeException("Borrow limit reached");
    }

    // Phase 2: decrement book available copies
    if (!book.tryBorrow()) {
        member.decrementBorrowCount();  // ROLLBACK phase 1
        throw new RuntimeException("No copies left");
    }

    // Both succeeded -- create slip
    return new BorrowSlip(memberId, isbn, loanDays);
}
```

**Rule:** check the cheaper/lower-contention resource first. Rollback is simpler.

### Ordered Locking for cross-entity transfers (Inventory)

```java
// Prevent deadlock: always lock in consistent ID order
Warehouse first = fromId.compareTo(toId) < 0 ? from : to;
Warehouse second = fromId.compareTo(toId) < 0 ? to : from;

synchronized (first) {
    synchronized (second) {
        from.removeStock(productId, qty);
        to.addStock(productId, qty);
    }
}
```

Without ordered locking, `transfer(A->B)` + `transfer(B->A)` = deadlock.

---

## 4. Payment -- Strategy + Idempotency

Identical pattern across ParkingLot, Library, Restaurant, Hotel:

```java
public interface PaymentModeStrategy {
    boolean validate();
    PaymentResult pay(double amount);
    PaymentResult refund(String txnId, double amount);
}
```

### PaymentProcessor with idempotency

```java
public class PaymentProcessor {
    private final Set<String> processedRequests = ConcurrentHashMap.newKeySet();

    public PaymentResult processPayment(PaymentModeStrategy strategy,
                                         String requestId, double amount) {
        if (!processedRequests.add(requestId)) {
            return new PaymentResult(FAILED, "Duplicate request");
        }
        if (!strategy.validate()) return new PaymentResult(FAILED, "Validation failed");
        return strategy.pay(amount);
    }
}
```

### Payment failure rollback

Consistent pattern: use `ConcurrentHashMap.remove()` as an atomic gate, then rollback if payment fails:

```java
// Only one thread can process this return/unpark
Ticket ticket = parkingTickets.remove(ticketId);
if (ticket == null) throw new RuntimeException("Invalid ticket");

// ... calculate fee, attempt payment ...

if (result.getStatus() == PaymentStatus.FAILED) {
    ticket.setExitTime(null);                     // undo
    parkingTickets.put(ticketId, ticket);          // put back
}
```

Same in Library (BorrowSlip), ParkingLot (Ticket).

---

## 5. Observer -- The Universal Notification Pattern

Present in ALL 6 implemented systems. Always the same structure:

```java
// 1. Interface
public interface XxxObserver {
    void onEvent(XxxEventData data);
}

// 2. Immutable event data carrier
public class XxxEventData {
    private final XxxEvent event;    // enum: what happened
    private final String entityId;   // which entity
    private final String detail;     // context
}

// 3. Subject (the orchestrator) -- CopyOnWriteArrayList for safe iteration
private final List<XxxObserver> observers = new CopyOnWriteArrayList<>();

public void subscribe(XxxObserver obs) { observers.add(obs); }

private void notifyObservers(XxxEventData data) {
    for (XxxObserver obs : observers) {    // snapshot iterator, safe
        obs.onEvent(data);
    }
}
```

### Why CopyOnWriteArrayList? (Java) / ImmutableList? (C#)

The core problem: someone calls `subscribe()` while `notifyObservers()` is iterating.

```
Thread A: notifyObservers() -- iterating observers list
Thread B: subscribe(newObserver) -- adds to observers list
Result with plain ArrayList: ConcurrentModificationException / crash
```

**Java -- CopyOnWriteArrayList:**
- Every write (add/remove) copies the internal array atomically
- Iterators work on a **snapshot** of the array at the time of iteration
- Thread B's add() creates a new array; Thread A's iterator still walks the old one
- Reads are lock-free (direct array access). Writes pay the copy cost.
- Perfect fit: observers are added rarely, iterated frequently.

**C# -- ImmutableList + ImmutableInterlocked:**
```csharp
private ImmutableList<IObserver> _observers = ImmutableList<IObserver>.Empty;

public void Subscribe(IObserver obs) {
    ImmutableInterlocked.Update(ref _observers, list => list.Add(obs));
}

private void NotifyObservers(EventData data) {
    var snapshot = _observers;  // immutable reference -- safe to iterate
    foreach (var obs in snapshot) obs.OnEvent(data);
}
```
- `ImmutableInterlocked.Update()` atomically swaps the reference to a new list
- The old list (being iterated) is untouched -- no copy, no crash
- Same snapshot semantics, different mechanism

**When NOT to use:** High-frequency writes (thousands of adds/removes per second). The copy cost per write adds up. For observer lists with rare writes + frequent reads, it's ideal.

---

## 6. Async Observer Decorator

Used in ParkingLot, Library, Inventory -- wraps any sync observer for non-blocking FIFO:

```java
public class AsyncObserver implements XxxObserver {
    private final XxxObserver delegate;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public AsyncObserver(XxxObserver delegate) { this.delegate = delegate; }

    @Override
    public void onEvent(XxxEventData data) {
        executor.submit(() -> delegate.onEvent(data));  // non-blocking, FIFO
    }

    public void shutdown() { executor.shutdown(); }
}
```

**Why SingleThreadExecutor?** Guarantees FIFO ordering -- events processed in submission order.
**Why not just make all observers async?** Caller decides. Some observers need sync (audit log consistency).

---

## 7. Decorator -- Stackable Billing

Used in Restaurant V2 for bill generation:

```java
public interface BillComponent {
    double calculateTotal();
    String getDescription();
}

public class BaseBill implements BillComponent {
    private final Order order;
    public double calculateTotal() { return order.getTotal(); }
    public String getDescription() { return "Base Bill"; }
}

public class TaxDecorator implements BillComponent {
    private final BillComponent wrapped;
    private final double taxRate;

    public double calculateTotal() {
        return wrapped.calculateTotal() * (1 + taxRate / 100);
    }
    public String getDescription() {
        return wrapped.getDescription() + " + Tax(" + taxRate + "%)";
    }
}

// Usage: stackable
BillComponent bill = new BaseBill(order);
bill = new TaxDecorator(bill, 5.0);              // 5% tax
bill = new ServiceChargeDecorator(bill, 50.0);    // flat Rs 50
bill.calculateTotal();  // accumulated through chain
```

---

## 8. Search/Filtering -- Stream Pipeline

```java
// Library -- dedicated SearchService with criteria object
public class BookSearchService {
    public List<Book> search(Collection<Book> catalog, SearchCriteria criteria) {
        return catalog.stream()
            .filter(b -> criteria.getTitle() == null ||
                    b.getTitle().toLowerCase().contains(criteria.getTitle().toLowerCase()))
            .filter(b -> criteria.getAuthor() == null ||
                    b.getAuthor().toLowerCase().contains(criteria.getAuthor().toLowerCase()))
            .filter(b -> criteria.getYear() == null ||
                    b.getPublicationYear() == criteria.getYear())
            .filter(b -> criteria.getAvailableOnly() == null ||
                    !criteria.getAvailableOnly() || b.getAvailableCopies() > 0)
            .collect(Collectors.toList());
    }
}

// Fluent criteria builder
List<Book> results = library.search(
    new SearchCriteria().setAuthor("martin").setAvailableOnly(true));
```

**Pattern:** null fields in criteria = match-all (no filter applied). Case-insensitive partial match for text. Exact match for numeric fields.

---

## 9. Producer-Consumer -- Kitchen Pipeline

Restaurant V2 is the only system using this -- but it's a powerful pattern:

```java
// Branch owns the pipeline
private final BlockingQueue<OrderItem> kitchenQueue = new LinkedBlockingQueue<>();
private final ExecutorService kitchen = Executors.newFixedThreadPool(numChefs);

// Chefs pull from queue (blocking)
private void cookLoop(Chef chef) {
    while (!Thread.currentThread().isInterrupted()) {
        OrderItem item = kitchenQueue.take();     // blocks until available
        chef.prepareItem(item);                   // ORDERED -> PREPARING -> READY
        notifyObservers(ORDER_READY, item);       // fires to all observers
    }
}

// Waiter listens as observer, serves via own executor
public class Waiter implements RestaurantObserver {
    private final ExecutorService serveLoop = Executors.newSingleThreadExecutor();

    public void onEvent(RestaurantEventData data) {
        if (data.getEvent() == ORDER_READY) {
            serveLoop.submit(() -> data.getReadyItem().nextState());  // READY -> SERVED
        }
    }
}
```

**Flow:** submitToKitchen() -> kitchenQueue -> Chef thread -> notifyObservers -> Waiter.onEvent -> serveLoop -> SERVED

---

## 10. State Machines via Enums

Linear status progressions managed via enums with a `nextState()` method:

```java
// Restaurant OrderItem
public enum OrderItemStatus {
    ORDERED, PREPARING, READY_FOR_PICKUP, SERVED
}

public void nextState() {
    switch (status) {
        case ORDERED -> status = OrderItemStatus.PREPARING;
        case PREPARING -> status = OrderItemStatus.READY_FOR_PICKUP;
        case READY_FOR_PICKUP -> status = OrderItemStatus.SERVED;
        case SERVED -> throw new RuntimeException("Already served");
    }
}
```

```
Hotel Room:     AVAILABLE -> RESERVED -> OCCUPIED -> MAINTENANCE -> AVAILABLE
Hotel Res:      CONFIRMED -> CHECKED_IN -> CHECKED_OUT  (or CANCELLED)
Restaurant:     ORDERED -> PREPARING -> READY_FOR_PICKUP -> SERVED
Task V1:        TODO -> IN_PROGRESS -> DONE  (State Pattern classes)
Task V2:        TODO -> IN_PROGRESS -> DONE  (inlined with per-task lock)
```

**When to use State Pattern classes vs enum?**
- State Pattern: when transition logic is complex and states have genuinely different behaviors (ATM, VendingMachine)
- Enum + nextState(): when transitions are linear and simple (Restaurant OrderItem, Hotel)
- Enum + per-entity lock: when transitions need atomicity under concurrency (Task V2)

---

## 11. Composite -- Parent-Child Tasks

Task Management uses the Composite pattern for subtask enforcement:

```java
// Parent can't complete until ALL children are DONE
public boolean completeTask() {
    synchronized (lock) {
        if (status != TaskStatus.IN_PROGRESS) return false;
        if (subtasks.stream().anyMatch(s -> s.getStatus() != TaskStatus.DONE)) {
            return false;  // subtasks not all done
        }
        status = TaskStatus.DONE;
    }
    return true;
}
```

The check and state change are under the same lock -- prevents TOCTOU race where a subtask gets reopened between the check and the parent's completion.

---

## 12. Concurrency Escalation Ladder

```
Level 1: CAS on single boolean        (ParkingLot spot)
Level 2: CAS loops on counters        (Library copies, Inventory stock)
Level 3: Two-phase CAS + compensation (Library borrow: member + book)
Level 4: Ordered locking              (Inventory cross-warehouse transfer)
Level 5: Per-resource private lock     (Hotel room booking with overlap detection)
Level 6: Producer-consumer queues      (Restaurant kitchen pipeline)
Level 7: Per-entity lock + immutable   (Task V2 atomic transitions + CopyOnWriteArrayList)
```

**Rule of thumb:**
- Single field mutation -> CAS (AtomicBoolean/AtomicInteger)
- Two resources, same type -> ordered locking (by ID comparison)
- Multi-step atomic operation -> synchronized on private lock
- Async pipeline -> BlockingQueue + thread pool
- Concurrent iteration + modification -> CopyOnWriteArrayList

---

## 13. Binding Entity Pattern (Receipt/Slip)

Most systems have an entity that links a user to a resource with timestamps:

```
Ticket       (ParkingLot)   = Floor + Spot + entryTime + exitTime
BorrowSlip   (Library)      = Member + Book + borrowDate + dueDate + returnDate
Reservation  (Hotel)        = Guest + Room + checkIn + checkOut
Reservation  (Restaurant)   = Customer + Table + dateTime
Order        (Restaurant)   = Table + List<OrderItem>
```

**Common behavior:**
- Created on "book/park/borrow"
- Stored in a ConcurrentHashMap keyed by ID
- `remove()` from map is the atomic gate for "return/unpark/checkout" -- only one thread wins
- Has timestamps for duration/fee calculation
- Rolled back (re-inserted) on payment failure

---

## 14. Version Progression Pattern

```
Restaurant V1 -> V2:
  V1: Tables + Orders + Reservations (simple)
  V2: + OrderItem state machine, BlockingQueue kitchen, Chef threadpool,
      Waiter as Observer with SingleThreadExecutor, Bill Decorator, PaymentStrategy

Task V1 -> V2:
  V1: State Pattern classes (TodoState, etc.), plain Lists, Observer + Strategy + Composite
  V2: State Pattern removed -- inlined with per-task lock. All Lists -> CopyOnWriteArrayList.
      Assignment/Priority under lock. Detailed race condition documentation.
```

**Pattern:** V1 = correct single-threaded design. V2 = add concurrency + richer patterns.

---

## 15. Cross-Problem Pattern Matrix

```
                 ParkingLot  Inventory  Library  Restaurant-V2  Hotel  Task-V2
Strategy           Y           Y         Y          Y           Y       Y
Observer           Y           Y         Y          Y           Y       Y
Async Observer     Y           Y         Y          -           -       -
Decorator          -           -         -          Y(bill)     -       -
CAS                Y           Y         Y          -           -       -
Ordered Locking    -           Y         -          -           -       -
Per-resource Lock  -           -         -          -           Y       Y
Producer-Consumer  -           -         -          Y           -       -
Composite          -           -         -          -           -       Y
Singleton          Y           -         Y          -           -       Y
Filter/Search      -           -         Y          -           Y       Y
State Machine      -           -         -          Y           Y       Y
```

---

## 16. Concurrency Toolkit Summary

```
Structure                     Usage                              Systems
-----------------------------------------------------------------------
ConcurrentHashMap             Entity maps (rooms, tickets...)    ALL
CopyOnWriteArrayList          Observer lists, audit logs         ALL
AtomicBoolean                 Spot occupancy (single CAS)        ParkingLot
AtomicInteger                 Stock/copy counts (CAS loops)      Library, Inventory
volatile                      Status fields, timestamps          ParkingLot, Library, Hotel
ConcurrentLinkedQueue         Available resource pools           ParkingLot
ConcurrentHashMap.newKeySet() Payment idempotency                ParkingLot, Library
LinkedBlockingQueue           Producer-consumer queues           Restaurant
synchronized(private lock)    Multi-step atomic ops              Inventory, Hotel, Task V2
Executors.newSingleThreadExec Async FIFO observer/serve loop     ParkingLot, Library, Inventory, Restaurant
Executors.newFixedThreadPool  Parallel workers (chefs)           Restaurant
```

---

## 17. Interview Approach (5-minute plan)

```
1. Identify the domain: what is being managed? (parking, books, rooms, inventory, tasks)

2. Draw the entity model:
   - Orchestrator (the "System" class)
   - Main entities (Room, Book, Product, Task)
   - Binding entity (Ticket, Slip, Reservation, Order)
   - Status enums for lifecycle

3. Identify patterns from requirements:
   - "different pricing/payment modes"     -> Strategy
   - "notifications/alerts"                -> Observer (+ async decorator if asked)
   - "stackable charges (tax, service)"    -> Decorator
   - "concurrent access"                   -> CAS for single-field, lock for multi-step
   - "search with filters"                 -> Stream pipeline with null-safe criteria
   - "parent must wait for children"       -> Composite
   - "queue of work for workers"           -> Producer-Consumer (BlockingQueue)
   - "booking with date ranges"            -> Per-resource lock with overlap detection

4. Code the orchestrator skeleton:
   - ConcurrentHashMap for entities
   - CopyOnWriteArrayList for observers
   - Injected strategy for pricing/payment
   - Public API: book(), cancel(), checkout()

5. Add concurrency:
   - CAS for hot counters (stock, copies)
   - Private lock for multi-step atomic ops (booking with overlap check)
   - Ordered locking for cross-entity operations (transfers)
   - ConcurrentHashMap.remove() as atomic gate for returns/unparks

6. Mention version evolution:
   "V1 is single-threaded correct. V2 adds per-entity locks, CAS,
    and replaces Lists with CopyOnWriteArrayList for thread safety."
```
