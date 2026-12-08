# Managing States -- Interview Revision Notes

Quick-reference patterns, approaches, and concurrency techniques extracted from:
ATM, VendingMachine, TrafficControlSystem (V1/V2/V3), CoffeeVendingMachine (V1/V2).

---

## Table of Contents

- [1. When to Use State Pattern (and When Not To)](#1-when-to-use-state-pattern-and-when-not-to)
- [2. State Pattern -- The Template](#2-state-pattern----the-template)
- [3. Chain of Responsibility -- Denomination Dispensing](#3-chain-of-responsibility----denomination-dispensing)
- [4. Observer Pattern -- Decoupled Notifications](#4-observer-pattern----decoupled-notifications)
- [5. Strategy Pattern -- Pluggable Behavior](#5-strategy-pattern----pluggable-behavior)
- [6. Decorator Pattern -- Composable Add-Ons](#6-decorator-pattern----composable-add-ons)
- [7. CAS (Compare-and-Swap) -- Lock-Free Stock](#7-cas-compare-and-swap----lock-free-stock)
- [8. Concurrency Patterns -- The Toolkit](#8-concurrency-patterns----the-toolkit)
- [9. Recurring Design Decisions](#9-recurring-design-decisions)
- [10. Pattern Selection Cheat Sheet](#10-pattern-selection-cheat-sheet)
- [11. Cross-Problem Pattern Matrix](#11-cross-problem-pattern-matrix)
- [12. Interview Approach (5-minute plan)](#12-interview-approach-5-minute-plan)

---

## 1. When to Use State Pattern (and When Not To)

### USE State Pattern when: same actions have genuinely different behavior per state

```
ATM:              insertCard() does something in Idle, errors in Authenticated
VendingMachine:   insertMoney() errors in Idle, adds balance in ProductSelected
CoffeeVM:         selectCoffee() works in Idle, errors in Dispensing
```

### DO NOT use State Pattern when: states are just display values

```
TrafficControl:   GREEN/YELLOW/RED are display states -- a light can't decide
                  when to transition because it doesn't know what OTHER lights
                  are doing. Only the Intersection knows the full picture.
                  Use an enum + external controller instead.
```

### Decision rule
```
Ask: "Does the entity ITSELF need to behave differently per state?"
  YES -> State Pattern (ATM, VendingMachine, CoffeeVM)
  NO, an external controller drives transitions -> Enum + Controller (TrafficControl)
```

---

## 2. State Pattern -- The Template

Every state machine in this category follows the same skeleton:

### Step 1: Define the state interface

```java
public interface MachineState {
    void action1(Machine machine);
    void action2(Machine machine);
    void action3(Machine machine);
}
```

Every possible user action is a method. Each state implements all of them.

### Step 2: Machine delegates everything to current state

```java
public class Machine {
    private MachineState currentState;

    public Machine() {
        this.currentState = new IdleState();  // always start in Idle
    }

    // Public API -- just delegates
    public void action1() { currentState.action1(this); }
    public void action2() { currentState.action2(this); }

    // Called by state classes to transition
    public void setState(MachineState state) { this.currentState = state; }
}
```

### Step 3: Each state handles valid actions, rejects invalid ones

```java
public class IdleState implements MachineState {
    @Override
    public void action1(Machine machine) {
        // This action IS valid in Idle -- do work, then transition
        machine.setState(new NextState());
    }

    @Override
    public void action2(Machine machine) {
        // This action is NOT valid in Idle -- print error, do nothing
        System.out.println("[Error] Cannot do action2 in Idle state");
    }
}
```

### Common state flows across problems

```
ATM:         Idle -> CardInserted -> Authenticated -> DispenseCash -> Idle
                     (ejectCard from any state -> Idle)

VendingMachine: Idle -> ProductSelected -> Dispensing -> Idle
                        (cancelTransaction -> return money -> Idle)

CoffeeVM:    Idle -> CoffeeSelected -> Dispensing -> Idle

Pattern: always a linear flow with Idle as the start/end.
         "Cancel/Eject" always returns to Idle.
```

---

## 3. Chain of Responsibility -- Denomination Dispensing

Used in: ATM, VendingMachine, CoffeeVendingMachine V2.

### The Pattern

```java
public abstract class DenominationHandler {
    protected final int denomination;
    protected int stock;
    private DenominationHandler next;

    public DenominationHandler setNext(DenominationHandler next) {
        this.next = next;
        return next;  // fluent chaining
    }

    public void dispense(int amount, Map<Integer, Integer> result) {
        if (amount >= denomination) {
            int count = amount / denomination;
            int available = Math.min(count, stock);  // limited by stock
            if (available > 0) {
                stock -= available;
                result.put(denomination, available);
                amount -= available * denomination;
            }
        }
        if (amount > 0 && next != null) {
            next.dispense(amount, result);  // pass remainder to next
        }
    }
}
```

### Building the chain

```java
DenominationHandler chain = new Handler(100, 10);  // 10 notes of Rs100
chain.setNext(new Handler(50, 10))
     .setNext(new Handler(20, 10))
     .setNext(new Handler(10, 10))
     .setNext(new Handler(5, 10));
```

### Two approaches (from ATM)

```
V1: Mutate-on-unwind -- each handler modifies ATM state directly.
    Simple, works for single-threaded.

V2: Plan-then-apply -- plan() is read-only, returns a DispensePlan.
    apply() mutates in one shot. Safer: ATM untouched if planning fails.
```

### When to use CoR vs Greedy Loop

```
Greedy loop (CoffeeVM V1):  No stock tracking. Unlimited coins assumed.
  int[] denoms = {100, 50, 20, 10, 5};
  for (int d : denoms) { count = amount / d; amount %= d; }
  Simple. 5 lines. Good for V1.

Chain of Responsibility:  Per-denomination stock. Can detect exhaustion.
  Each handler has its own stock count.
  Good for V2+ when you need stock awareness.
```

---

## 4. Observer Pattern -- Decoupled Notifications

Used in: TrafficControl (signal changes), VendingMachine (low-stock), CoffeeVM (low-stock).

### The Pattern

```java
public interface InventoryObserver {
    void onLowStock(String item, int remaining, int threshold);
}

public class LowStockAlert implements InventoryObserver {
    @Override
    public void onLowStock(String item, int remaining, int threshold) {
        System.out.printf("[LOW STOCK] %s: %d remaining (threshold: %d)%n",
                item, remaining, threshold);
    }
}
```

### Firing the event

```java
// After dispensing, check threshold
if (quantity <= threshold) {
    for (InventoryObserver obs : observers) {
        obs.onLowStock(product.getName(), quantity, threshold);
    }
}
```

### Why CopyOnWriteArrayList? (Java) / ImmutableList? (C#)

```
Thread A: notifyObservers() -- iterating observers
Thread B: subscribe(newObserver) -- adds to list
Plain ArrayList -> ConcurrentModificationException
```

**Java -- CopyOnWriteArrayList:**
- Writes copy the array. Iterators see a snapshot. Reads are lock-free.
- Observers are added rarely, iterated frequently -- perfect fit.

**C# -- ImmutableList + ImmutableInterlocked:**
```csharp
private ImmutableList<IObserver> _observers = ImmutableList<IObserver>.Empty;

public void Subscribe(IObserver obs) {
    ImmutableInterlocked.Update(ref _observers, list => list.Add(obs));
}

private void NotifyObservers(string msg) {
    var snapshot = _observers;  // immutable -- safe to iterate
    foreach (var obs in snapshot) obs.OnEvent(msg);
}
```
- Atomic reference swap via `ImmutableInterlocked.Update()`. Old list untouched during iteration.

### Where Observer appears in this category

```
TrafficControl:   onSignalChanged(intersectionId, direction, oldState, newState)
VendingMachine:   onLowStock(slotId, product, remaining, threshold)
CoffeeVM:         onLowStock(ingredient, remaining, threshold)
```

---

## 5. Strategy Pattern -- Pluggable Behavior

Used in: VendingMachine (payment), CoffeeVM (payment), TrafficControl V3 (SignalPlan).

### Payment Strategy (VendingMachine / CoffeeVM)

```java
public interface PaymentModeStrategy {
    PaymentResult process(int amount);
}

public class CashPayment implements PaymentModeStrategy {
    @Override
    public PaymentResult process(int amount) {
        return new PaymentResult(true, "Cash payment of Rs " + amount);
    }
}

public class CardPayment implements PaymentModeStrategy {
    @Override
    public PaymentResult process(int amount) {
        // validate card, process...
        return new PaymentResult(true, "Card payment of Rs " + amount);
    }
}
```

### Configuration Strategy (TrafficControl V3)

```java
// Same cycle loop logic, different "strategy" (plan)
SignalPlan standard = SignalPlan.standard4Way(5000, 2000);
SignalPlan tJunction = new SignalPlan(List.of(
    SignalPhase.nsGreen(4000),
    SignalPhase.nsYellow(1500),
    SignalPhase.eastOnlyGreen(3000),
    SignalPhase.eastOnlyYellow(1500)
));
// The cycle loop is IDENTICAL. Only the plan differs.
```

---

## 6. Decorator Pattern -- Composable Add-Ons

Used in: CoffeeVendingMachine V2.

### When to use Decorator vs List

```
Decorator: wrapping layers that accumulate a result.
  c = new BaseCoffee(espresso);                    // Rs 100
  c = new ExtraShotDecorator(c);                   // Rs 130
  c = new SyrupDecorator(c);                       // Rs 155
  c.getPrice();  // walks the chain: 100 + 30 + 25 = 155

List<AddOn>: manual loops needed.
  int price = recipe.getPrice();
  for (AddOn a : addOns) price += a.getPrice();    // extra loop

Decorator is cleaner when results ACCUMULATE through layers.
```

### The Pattern

```java
public interface Coffee {
    String getDescription();
    int getPrice();
    Map<Ingredient, Integer> getIngredients();
}

public class BaseCoffee implements Coffee {
    private final CoffeeRecipe recipe;
    // delegates to recipe
}

public abstract class CoffeeDecorator implements Coffee {
    protected final Coffee wrapped;
    public CoffeeDecorator(Coffee wrapped) { this.wrapped = wrapped; }
}

public class ExtraShotDecorator extends CoffeeDecorator {
    @Override
    public int getPrice() { return wrapped.getPrice() + 30; }

    @Override
    public Map<Ingredient, Integer> getIngredients() {
        Map<Ingredient, Integer> map = new HashMap<>(wrapped.getIngredients());
        map.merge(Ingredient.COFFEE, 30, Integer::sum);
        return map;
    }
}
```

---

## 7. CAS (Compare-and-Swap) -- Lock-Free Stock

Used in: VendingMachine (Slot.tryDispense).

### The Pattern

```java
public class Slot {
    private final AtomicInteger quantity;

    // Lock-free: only one thread wins the last item
    public boolean tryDispense() {
        while (true) {
            int current = quantity.get();
            if (current <= 0) return false;              // out of stock
            if (quantity.compareAndSet(current, current - 1)) {
                return true;                             // won the race
            }
            // CAS failed: another thread decremented first. Retry.
        }
    }
}
```

### When to use CAS vs synchronized

```
CAS (AtomicInteger.compareAndSet):
  Single field, single operation. Lock-free. High throughput.
  Example: decrementing stock count.

synchronized:
  Multi-step operations that must be atomic together.
  Example: "check state + check stock + deduct + dispense + return change"
  VendingMachine uses BOTH: synchronized for the full transaction,
  CAS for the individual stock deduction inside it.
```

---

## 8. Concurrency Patterns -- The Toolkit

Every problem in this category uses a subset of these:

### Per-entity lock for atomic state transitions

```java
// Machine-level lock -- serializes the full transaction
private final Object lock = new Object();

public void insertMoney(int amount) {
    synchronized (lock) {
        currentState.insertMoney(this, amount);
    }
}
```

Used in: ATM (AtmMachine), VendingMachine, CoffeeVM, TrafficControl (Intersection).

### volatile boolean for shutdown / emergency flags

```java
private volatile boolean running = true;
private volatile boolean inEmergency = false;  // TrafficControl V2+

public void stop() {
    running = false;
    cycleThread.interrupt();  // unblock sleep
}
```

Used in: TrafficControl (all versions).
Why volatile: flag is written by one thread (main), read by another (cycle thread).
No lock needed -- just visibility.

### ConcurrentHashMap for thread-safe registries

```java
private final Map<String, Intersection> intersections = new ConcurrentHashMap<>();
```

Used in: TrafficControlSystem, AtmRepository.

### CopyOnWriteArrayList for observer lists

```java
private final List<TrafficObserver> observers = new CopyOnWriteArrayList<>();

// Safe: add() during iteration won't crash
public void notifyObservers(String msg) {
    for (TrafficObserver obs : observers) {    // snapshot iterator
        obs.onSignalChanged(...);
    }
}
```

Used in: TrafficControl, VendingMachine, CoffeeVM.
Why: observers are added rarely, iterated frequently. COWAL optimizes for this.

### ConcurrentHashMap.newKeySet() for idempotency

```java
private final Set<String> processedRequests = ConcurrentHashMap.newKeySet();

public PaymentResult process(String requestId, int amount) {
    if (!processedRequests.add(requestId)) {
        return new PaymentResult(false, "Duplicate request");
    }
    // process payment...
}
```

Used in: PaymentProcessor (VendingMachine, CoffeeVM).

---

## 9. Recurring Design Decisions

### Data over class hierarchies

```
Products, CoffeeRecipes, SignalPhases are all DATA objects, not subclass trees.
Adding a new variant = new data instance, zero new classes.

  new Product("COKE", "Coca Cola", 40, 3);           // no CocaCola extends Product
  new CoffeeRecipe("Espresso", 100, Map.of(...));     // no Espresso extends CoffeeRecipe
  new SignalPhase("NS_GREEN", Map.of(N,GREEN,...));    // no NsGreenPhase extends SignalPhase
```

### Invalid actions: print error, don't throw

```
All state machines in this category print an error and return for invalid actions.
They never throw exceptions. Consistent across ATM, VendingMachine, CoffeeVM.

  System.out.println("[Error] Select a product first");
  return;  // stay in current state
```

### Entity vs Controller separation (ATM)

```
Atm = data entity (denomination counts, status, ID). Persistable. No session state.
AtmMachine = behavioral controller (current card, state object, CoR chain, txn log).
Two users at different ATMs = two AtmMachine instances wrapping two Atm entities.
```

### Version progression pattern

```
V1: Core state machine + basic features (greedy change, simple cycle)
V2: Add robustness (stock-aware CoR, Decorator, emergency override)
V3: Configuration-driven (SignalPlan replaces hardcoded logic)
```

---

## 10. Pattern Selection Cheat Sheet

```
Requirement                              -> Pattern
─────────────────────────────────────────────────────────────
Same actions, different behavior per state -> State Pattern
Denomination/currency dispensing           -> Chain of Responsibility
Payment modes (cash, card, UPI)            -> Strategy
Low-stock / signal-change alerts           -> Observer
Composable add-ons that accumulate price   -> Decorator
Lock-free single-field mutation            -> CAS (AtomicInteger)
Multi-step atomic operations               -> synchronized lock
Thread-safe registry of entities           -> ConcurrentHashMap
Safe observer iteration during add/remove  -> CopyOnWriteArrayList
Shutdown/emergency signaling across threads-> volatile boolean
Duplicate request prevention               -> ConcurrentHashMap.newKeySet()
States are display values, not behaviors   -> Enum + External Controller
```

---

## 11. Cross-Problem Pattern Matrix

```
                    ATM    VendingMachine   TrafficControl   CoffeeVM-V1   CoffeeVM-V2
State Pattern        Y          Y               -               Y              Y
Chain of Resp.       Y          Y               -               -              Y
Observer             -          Y               Y               Y              Y
Strategy             -          Y               Y(V3)           Y              Y
Decorator            -          -               -               -              Y
CAS/AtomicInteger    -          Y               -               -              -
volatile flags       -          -               Y               -              -
synchronized lock    -          Y               Y               Y              Y
ConcurrentHashMap    Y          Y               Y               -              -
CopyOnWriteArrayList -          Y               Y               Y              Y
```

---

## 12. Interview Approach (5-minute plan)

```
1. Clarify: what does the machine DO? (dispense cash, products, coffee, control signals)

2. Identify states: draw the state diagram first.
   "Idle -> [action] -> NextState -> [action] -> Idle"
   Ask: do states have DIFFERENT BEHAVIORS? If yes -> State Pattern. If no -> Enum.

3. Identify patterns from requirements:
   - "dispense change" -> Chain of Responsibility
   - "multiple payment modes" -> Strategy
   - "low stock alerts" -> Observer
   - "customizable add-ons" -> Decorator
   - "concurrent access" -> Lock + CAS

4. Code the state interface + machine + 1 concrete state.
   The interviewer sees the structure. Add more states as needed.

5. Add concurrency: synchronized on machine for state transitions,
   CAS for stock, COWAL for observers.

6. Mention V2 evolution: "In a follow-up, I'd add stock-aware change (CoR),
   Decorator for add-ons, or plan-driven configuration."
```
