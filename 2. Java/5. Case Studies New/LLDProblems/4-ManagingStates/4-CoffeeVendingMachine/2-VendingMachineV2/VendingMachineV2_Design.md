# Vending Machine V2 -- LLD

## What V2 Adds Over V1

```
V1: State Pattern + Strategy Payment + Observer Inventory + Greedy Change.
V2: + Decorator (coffee add-ons) + Chain of Responsibility (change with stock).

New in V2:
  - Decorator pattern for coffee customization:
    BaseCoffee (wraps CoffeeRecipe) -> ExtraShotDecorator -> MilkFoamDecorator -> SyrupDecorator
    Each decorator wraps a Coffee and adds its own price + ingredients on top.
    getPrice() and getIngredients() accumulate through the chain.

  - Chain of Responsibility for change dispensing:
    DenominationHandler chain: Rs100 -> Rs50 -> Rs20 -> Rs10 -> Rs5.
    Each handler has its own stock count.
    Dispenses as many as possible from stock, passes remainder to next handler.
    Can report when a denomination is out of stock (V1's greedy loop couldn't).
```

---

## Table of Contents
- [1. Domain Notes](#1-domain-notes)
- [2. Requirements](#2-requirements)
- [3. Core Entities (Top-Down)](#3-core-entities-top-down)
- [4. Entity Details (V2 additions)](#4-entity-details-v2-additions)
- [5. Interaction Flows](#5-interaction-flows)
- [6. Design Patterns](#6-design-patterns)
- [7. Concurrency](#7-concurrency)

---

## 1. Domain Notes

```
Everything from V1 applies, plus:

Decorator Pattern -- coffee add-ons:
  After selectCoffee(), the user can call addExtraShot(), addMilkFoam(), addSyrup().
  Each wraps the current Coffee object with a decorator.
  The final price and ingredients are the SUM of the entire chain:
    BaseCoffee(Espresso Rs100, coffee=30, water=50)
      -> ExtraShotDecorator(+Rs30, +coffee=30)
        -> SyrupDecorator(+Rs25, +sugar=10)
    Total: Rs155, coffee=60, water=50, sugar=10

  The DispensingState calls coffee.getPrice() and coffee.getIngredients()
  which walk the decorator chain and accumulate everything.

  Why Decorator and not a List<AddOn>?
    Decorator composes naturally -- each layer adds to the result of the inner.
    getPrice() just calls wrapped.getPrice() + ownPrice.
    No manual loop over add-ons. No separate "total calculator" class.
    Each decorator is independently testable.

Chain of Responsibility -- cash change:
  V1 used a greedy loop with unlimited denominations.
  V2 gives each denomination its own stock (10 notes of Rs100, 10 coins of Rs50, etc.).
  When stock runs out for a denomination, the handler skips it and passes to the next.

  DenominationHandler chain: Rs100 -> Rs50 -> Rs20 -> Rs10 -> Rs5
  Each handler: take as many as possible (limited by stock), pass remainder to next.
  If the entire chain can't cover the amount, leftover is reported.
```

---

## 2. Requirements

### Functional (V1 + V2)
1-7: Same as V1
8. **[V2] Users can customize coffee with add-ons (extra shot, milk foam, syrup)**
9. **[V2] Add-on prices and ingredients accumulate on top of base coffee**
10. **[V2] Change dispensing tracks per-denomination stock**

### Non-Functional
Same as V1, plus:
- Decorators are composable -- any combination of add-ons works
- Chain handles denomination exhaustion gracefully

---

## 3. Core Entities (Top-Down)

```
VendingMachine (orchestrator)
  |-- VendingMachineState (State Pattern -- same as V1)
  |-- Map<CoffeeType, CoffeeRecipe> menu
  |-- Inventory
  |-- PaymentProcessor + PaymentModeStrategy
  |
  |-- [V2] Coffee (interface -- Decorator Pattern)
  |     |-- BaseCoffee (wraps CoffeeRecipe)
  |     +-- CoffeeDecorator (abstract)
  |           |-- ExtraShotDecorator (+30ml coffee, +Rs30)
  |           |-- MilkFoamDecorator (+50ml milk, +Rs20)
  |           +-- SyrupDecorator (+10ml sugar, +Rs25)
  |
  +-- [V2] DenominationHandler (Chain of Responsibility)
        |-- Rs100 -> Rs50 -> Rs20 -> Rs10 -> Rs5
        +-- ChangeChainBuilder (factory)
```

---

## 4. Entity Details (V2 additions)

### Coffee (interface -- Decorator component)

| Method | Description |
|---|---|
| `getDescription()` | Full name including add-ons: "Espresso + Extra Shot + Vanilla Syrup" |
| `getPrice()` | Total price including all add-ons |
| `getIngredients()` | Total ingredients including all add-ons |

### BaseCoffee (concrete component)

| Field/Method | Description |
|---|---|
| `CoffeeRecipe recipe` | The base recipe being wrapped |
| `getDescription()` | Recipe name: "Espresso" |
| `getPrice()` | Recipe price: Rs 100 |
| `getIngredients()` | Recipe ingredients: {COFFEE=30, WATER=50} |

### CoffeeDecorator (abstract decorator)

| Field/Method | Description |
|---|---|
| `Coffee wrapped` | The inner coffee (base or another decorator) |
| All methods | Delegate to wrapped by default. Subclasses override to ADD. |

### ExtraShotDecorator

| What it adds | +30ml COFFEE, +Rs 30 |
|---|---|
| `getDescription()` | wrapped.getDescription() + " + Extra Shot" |
| `getPrice()` | wrapped.getPrice() + 30 |
| `getIngredients()` | wrapped.getIngredients() + {COFFEE: +30} |

### MilkFoamDecorator

| What it adds | +50ml MILK, +Rs 20 |

### SyrupDecorator

| What it adds | +10ml SUGAR, +Rs 25 |

### DenominationHandler (Chain of Responsibility)

| Field/Method | Description |
|---|---|
| `int denomination` | Rs 100, 50, 20, 10, or 5 |
| `int stock` | How many coins/notes of this denomination are available |
| `DenominationHandler next` | Next handler in chain (smaller denomination) |
| `setNext(handler)` | Fluent API: h100.setNext(h50).setNext(h20)... |
| `dispense(amount, result)` | Take as many as possible from stock, pass remainder to next |
| `restock(count)` | Add stock for this denomination |

```
Example: change = Rs 45, chain stock: Rs100=0, Rs50=0, Rs20=5, Rs10=5, Rs5=5

Rs100: 45 < 100, skip -> next
Rs50:  45 < 50, skip -> next
Rs20:  45/20 = 2, stock has 5, dispense 2, remaining = 5 -> next
Rs10:  5 < 10, skip -> next
Rs5:   5/5 = 1, stock has 5, dispense 1, remaining = 0
Result: {20=2, 5=1}
```

### ChangeChainBuilder

| Method | Description |
|---|---|
| `build(stock100, stock50, stock20, stock10, stock5)` | Creates and links the chain |

---

## 5. Interaction Flows

### Customized Coffee (Decorator in action)

```
1. machine.selectCoffee(ESPRESSO)        -> BaseCoffee(Espresso Rs100)
2. machine.addExtraShot()                -> ExtraShotDecorator(BaseCoffee)
                                            description: "Espresso + Extra Shot"
                                            price: 100 + 30 = 130
                                            ingredients: {COFFEE=60, WATER=50}
3. machine.addSyrup("Vanilla")           -> SyrupDecorator(ExtraShotDecorator(BaseCoffee))
                                            description: "Espresso + Extra Shot + Vanilla Syrup"
                                            price: 130 + 25 = 155
                                            ingredients: {COFFEE=60, WATER=50, SUGAR=10}
4. machine.insertMoney(200)              -> 200 >= 155, auto-dispense
5. DispensingState:
   a. inventory.deductMap({COFFEE=60, WATER=50, SUGAR=10})
   b. change = 200 - 155 = 45
   c. chain.dispense(45, result) -> {20=2, 5=1}
```

### Chain of Responsibility Change Flow

```
dispense(100, result):
  Rs100 handler: 100/100=1, stock=10, dispense 1 (stock->9), remaining=0 -> done
  Result: {100=1}

dispense(45, result):
  Rs100 handler: 45 < 100, skip -> next
  Rs50 handler:  45 < 50, skip -> next
  Rs20 handler:  45/20=2, stock=10, dispense 2 (stock->8), remaining=5 -> next
  Rs10 handler:  5 < 10, skip -> next
  Rs5 handler:   5/5=1, stock=10, dispense 1 (stock->9), remaining=0 -> done
  Result: {20=2, 5=1}

dispense(100, result) when Rs100 stock=0:
  Rs100 handler: stock=0, skip -> next
  Rs50 handler:  100/50=2, stock=10, dispense 2 (stock->8), remaining=0 -> done
  Result: {50=2}
```

---

## 6. Design Patterns

| Pattern | V1 | V2 | Where |
|---------|----|----|-------|
| **State** | Yes | Yes | Idle, CoffeeSelected, Dispensing |
| **Strategy** | Yes | Yes | PaymentModeStrategy: Cash, Card |
| **Observer** | Yes | Yes | InventoryObserver / LowStockAlert |
| **Decorator** | No | Yes | Coffee add-ons: ExtraShot, MilkFoam, Syrup |
| **Chain of Resp.** | No | Yes | DenominationHandler chain for change |

### V1 vs V2 Change Dispensing

```
V1 (greedy loop):
  int[] denominations = {100, 50, 20, 10, 5};
  for each: count = amount / denom, amount %= denom;
  Simple. No stock tracking. Unlimited coins assumed.

V2 (Chain of Responsibility):
  Each denomination has its own handler with stock.
  Handler: dispense as many as stock allows, pass remainder to next.
  Can detect when a denomination is exhausted.
  Can report partial change ("Rs 5 could not be dispensed -- out of coins").
```

### Why Decorator for Add-ons (not a List)?

```
With Decorator:
  Coffee c = new BaseCoffee(espresso);
  c = new ExtraShotDecorator(c);     // wraps
  c = new SyrupDecorator(c, "Van");  // wraps again
  c.getPrice();        // 100 + 30 + 25 = 155 (walks the chain automatically)
  c.getIngredients();  // {COFFEE=60, WATER=50, SUGAR=10} (accumulated)

With List<AddOn>:
  List<AddOn> addOns = List.of(new ExtraShot(), new Syrup("Van"));
  int price = recipe.getPrice();
  for (AddOn a : addOns) price += a.getPrice();  // manual loop
  Map<Ingredient, Integer> ingredients = new HashMap<>(recipe.getIngredients());
  for (AddOn a : addOns) a.addTo(ingredients);    // another manual loop

Decorator is cleaner: one call, chain handles accumulation.
```

---

## 7. Concurrency

Same as V1. The machine-level lock protects state transitions,
inventory deduction, and change dispensing atomically.

| Component | Mechanism | Why |
|---|---|---|
| `VendingMachine.lock` | `synchronized` | Atomic state transitions |
| `Inventory` | Mutated inside machine lock | No separate lock needed |
| `DenominationHandler.stock` | Mutated inside machine lock | Chain stock is per-machine |

### Project Structure
```
vendingmachine/
|-- state/
|   |-- VendingMachineState.java
|   |-- IdleState.java
|   |-- CoffeeSelectedState.java
|   +-- DispensingState.java
|-- entities/
|   |-- VendingMachine.java
|   |-- CoffeeRecipe.java
|   +-- Inventory.java
|-- decorator/                           [V2]
|   |-- Coffee.java                     (interface: getDescription, getPrice, getIngredients)
|   |-- BaseCoffee.java                 (wraps CoffeeRecipe)
|   |-- CoffeeDecorator.java           (abstract: delegates to wrapped)
|   |-- ExtraShotDecorator.java         (+30ml coffee, +Rs30)
|   |-- MilkFoamDecorator.java          (+50ml milk, +Rs20)
|   +-- SyrupDecorator.java             (+10ml sugar, +Rs25)
|-- chain/                               [V2]
|   |-- DenominationHandler.java        (per-denomination with stock)
|   +-- ChangeChainBuilder.java         (builds Rs100->Rs50->Rs20->Rs10->Rs5)
|-- payment/
|   |-- PaymentModeStrategy.java
|   |-- CashPayment.java
|   |-- CardPayment.java
|   |-- PaymentProcessor.java
|   +-- PaymentResult.java
|-- enums/
|   |-- CoffeeType.java
|   +-- Ingredient.java
|-- observer/
|   |-- InventoryObserver.java
|   +-- LowStockAlert.java
+-- Main.java
```
