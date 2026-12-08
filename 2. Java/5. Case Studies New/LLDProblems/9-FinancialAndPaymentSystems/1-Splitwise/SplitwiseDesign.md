# Splitwise — LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Split Strategies](#6-split-strategies)
- [7. Interaction Flows](#7-interaction-flows)
- [8. Debt Simplification Algorithm](#8-debt-simplification-algorithm)
- [9. Design Patterns Used](#9-design-patterns-used)
- [10. Project Structure](#10-project-structure)

---

## 1. Problem Statement

Design a Splitwise-like expense sharing system where groups of people share expenses. The system tracks running pairwise balances and can simplify complex debt graphs into minimal transactions.

---

## 2. Requirements

### Functional
1. Create groups with members
2. Add expenses with pluggable split strategies (Equal, Percentage)
3. Track pairwise balances per user per group
4. Simplify debts into minimal transactions using greedy algorithm
5. Handle rounding in equal splits (first person absorbs fractional difference)

### Non-Functional
1. OOP with clear separation of concerns
2. Extensible — new split strategies without modifying existing code
3. Clean layered architecture (Facade → Services → Entities)

---

## 3. Domain Notes

```
SETUP
  Users form a Group. Each User in the group gets a BalanceSheet.
  A BalanceSheet is PER USER PER GROUP — it tracks what this user owes/is owed
  by every other member, as a Map<User, double>.
    positive value = they owe me
    negative value = I owe them

ADD EXPENSE FLOW
  1. Alice pays $120 dinner for Alice, Bob, Charlie, Dave.
  2. Client calls: GroupService.addExpense(groupId, alice, 120, EQUAL, [alice, bob, charlie, dave])
  3. GroupService (Facade) delegates to ExpenseService.
  4. ExpenseService asks SplitStrategyFactory for the strategy matching EQUAL.
     Factory returns an EqualSplitStrategy instance.
  5. EqualSplitStrategy.split(120, alice, [alice, bob, charlie, dave]):
       perPerson = floor(120 * 100 / 4) / 100 = $30.00
       Returns: [alice=$30, bob=$30, charlie=$30, dave=$30]
  6. ExpenseService passes the splits to BalanceSheetService.updateBalances():
       For each split participant (skip alice — can't owe yourself):
         alice's sheet:  balances[bob] += 30     (bob owes alice 30)
         bob's sheet:    balances[alice] -= 30   (bob owes alice 30)
         ...same for charlie and dave.
     After this expense, alice's sheet shows:
       bob: +30, charlie: +30, dave: +30  (they each owe her)
     Bob's sheet shows: alice: -30 (he owes her)
  7. The Expense object is stored in group.expenses for history.

ROUNDING
  $100 split 3 ways:
    perPerson = floor(100 * 100 / 3) / 100 = $33.33
    remainder = 100 - (33.33 × 3) = $0.01
    First person absorbs it: $33.34, $33.33, $33.33

PERCENTAGE SPLIT
  splitDetails map: userId → percentage (must sum to 100).
  $2000 rent: alice 30%, bob 25%, charlie 25%, dave 20%
  → alice: $600, bob: $500, charlie: $500, dave: $400
  Balance update works the same way as equal — just different split amounts.

SIMPLIFY DEBTS FLOW
  After many expenses, the pairwise balances form a complex debt graph.
  Goal: reduce to minimal transactions.

  1. Client calls: GroupService.simplifyDebts(groupId)
  2. SettleUpService calculates NET balance per user:
       For each member, sum all their pairwise balances.
       alice: +70  (net: others owe her $70 total)
       bob:   -30  (net: he owes others $30 total)
       charlie: -20
       dave:  -20
  3. Separate into two heaps (both max-heap by amount):
       givers:    [alice: 70]           — positive net = owed money = will receive
       receivers: [bob: 30, charlie: 20, dave: 20] — negative net = owe money = will pay
  4. Greedy match loop:
       Pop biggest giver (alice: 70) + biggest receiver (bob: 30)
       settled = min(70, 30) = 30
       → "Bob pays Alice $30"
       alice remainder: 40 → push back
       bob: settled.

       Pop alice: 40, charlie: 20
       → "Charlie pays Alice $20", alice remainder: 20

       Pop alice: 20, dave: 20
       → "Dave pays Alice $20", both settled.

  Result: 3 clean transactions instead of many pairwise debts.

ARCHITECTURE
  Client → GroupService (Facade)
               ├─► GroupRepo (stores groups — HashMap, swappable to DB)
               ├─► ExpenseService (creates expenses, applies splits)
               │       ├─► SplitStrategyFactory → SplitStrategy (Equal / Percentage)
               │       └─► BalanceSheetService (updates pairwise balances per group)
               └─► SettleUpService (simplifies debts using greedy heap algorithm)

LIMITATION (V1)
  All expenses must belong to a group. No 1:1 expenses without a group.
```

---

## 4. Core Entities (Top-Down)

```
GroupService (Facade — client-facing)
  ├── GroupRepo (stores/retrieves groups)
  ├── ExpenseService (creates expenses, applies splits)
  │     ├── SplitStrategyFactory → ISplitStrategy (Equal, Percentage)
  │     └── BalanceSheetService (updates pairwise balances per group)
  └── SettleUpService (simplifies debts using greedy heap algorithm)

Entities:
  ├── User (id, name, email, phone)
  ├── Group (id, name, members, expenses, balanceSheets)
  ├── Expense (id, description, amount, paidBy, splits, splitType)
  ├── Split (user, amount)
  └── BalanceSheet (totalOwed, totalOwing, balances map)

Enums:
  └── SplitType (EQUAL, PERCENTAGE)
```

---

## 5. Entity Details

### User

| Field | Description |
|---|---|
| `String id` | Unique identifier |
| `String name` | Display name |
| `String email` | Email address |
| `String phone` | Phone number |
| `equals/hashCode` | Based on id — two Users with same id are equal |

### Group

| Field/Method | Description |
|---|---|
| `String id` | Unique group identifier |
| `String name` | Group name |
| `List<User> members` | Group members |
| `List<Expense> expenses` | All expenses in this group |
| `Map<User, BalanceSheet> balanceSheets` | Per-user balance sheets |
| `addMember(user)` | Adds member + initializes their balance sheet |

### Expense

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String description` | What the expense was for |
| `double amount` | Total amount |
| `User paidBy` | Who paid |
| `List<Split> splits` | How the amount is divided |
| `SplitType splitType` | Which strategy was used |

### Split

| Field | Description |
|---|---|
| `User user` | Who owes this portion |
| `double amount` | How much they owe |

### BalanceSheet (per-user-per-group)

| Field/Method | Description |
|---|---|
| `double totalOwed` | Total amount others owe this user |
| `double totalOwing` | Total amount this user owes others |
| `Map<User, Double> balances` | Pairwise: positive = they owe me, negative = I owe them |
| `updateBalance(other, amount)` | Adjusts pairwise balance with another user |

---

## 6. Split Strategies

### EqualSplitStrategy

```
Divide total equally among all participants.
Rounding: floor to 2 decimals, first person absorbs the remainder.

Example: $100 split 3 ways
  perPerson = floor(100 * 100 / 3) / 100 = floor(3333.33) / 100 = $33.33
  remainder = 100 - (33.33 * 3) = 100 - 99.99 = $0.01
  Person 1: $33.34, Person 2: $33.33, Person 3: $33.33
```

### PercentageSplitStrategy

```
Each participant pays a percentage of the total.
splitDetails: userId → percentage (must sum to 100).

Example: $2000 rent, 4 people
  Alice 30%, Bob 25%, Charlie 25%, Dave 20%
  Alice: $600, Bob: $500, Charlie: $500, Dave: $400
```

### SplitStrategyFactory

```
getStrategy(EQUAL)      → new EqualSplitStrategy()
getStrategy(PERCENTAGE) → new PercentageSplitStrategy()
```

---

## 7. Interaction Flows

### Add Expense

```
1. Client calls GroupService.addExpense(groupId, paidBy, amount, splitType, participants)
2. GroupService delegates to ExpenseService
3. ExpenseService asks SplitStrategyFactory for the correct strategy
4. strategy.split() returns List<Split>
5. BalanceSheetService.updateBalances():
   For each split (except paidBy):
     paidBy's sheet: balances[splitUser] += amount    (they owe me more)
     paidBy's sheet: totalOwed += amount
     splitUser's sheet: balances[paidBy] -= amount    (I owe them more)
     splitUser's sheet: totalOwing += amount
6. Expense stored in group.expenses
```

### Simplify Debts

```
1. Client calls GroupService.simplifyDebts(groupId)
2. SettleUpService calculates net balance per user:
   net = sum of all pairwise balances for that user
   positive net = others owe me (I'm a giver in settlement)
   negative net = I owe others (I'm a receiver in settlement)
3. Separate into:
   givers: max-heap by amount (biggest creditor first)
   receivers: max-heap by amount (biggest debtor first)
4. Greedy loop:
   a. Pop biggest giver and biggest receiver
   b. settled = min(giver.amount, receiver.amount)
   c. Record: receiver pays giver $settled
   d. Push remainders back into heaps
   e. Repeat until both heaps empty
```

---

## 8. Debt Simplification Algorithm

```
Example:
  After multiple expenses, net balances are:
    Alice: +$70   (others owe her $70)
    Bob:   -$30   (he owes others $30)
    Charlie: -$20 (he owes others $20)
    Dave:  -$20   (he owes others $20)

  Greedy settlement:
    Step 1: Bob pays Alice $30    → Alice remaining: $40, Bob: settled
    Step 2: Charlie pays Alice $20 → Alice remaining: $20, Charlie: settled
    Step 3: Dave pays Alice $20    → Alice: settled, Dave: settled

  Result: 3 transactions instead of potentially many pairwise debts.

Why max-heap?
  Matching the biggest creditor with the biggest debtor minimizes
  the number of transactions. Each step fully settles at least one person.

In Java: PriorityQueue with reversed comparator for max-heap behavior.
  Both heaps store positive amounts (Math.abs of net balance).
  Comparator: (a, b) -> Double.compare(b.balance, a.balance) → biggest first.
```

---

## 9. Design Patterns Used

### 1. Strategy Pattern — Split Logic

```
Problem: Different ways to split expenses (equal, percentage, exact amounts).
Solution: ISplitStrategy interface with pluggable implementations.
Extensibility: New split type (e.g., ExactSplitStrategy) → new class, zero changes.
```

### 2. Factory Pattern — SplitStrategyFactory

```
Problem: Client shouldn't know which strategy class to instantiate.
Solution: SplitStrategyFactory.getStrategy(SplitType) returns the right strategy.
```

### 3. Facade Pattern — GroupService

```
Problem: Client shouldn't interact directly with ExpenseService, BalanceSheetService, etc.
Solution: GroupService wraps all internal services behind a clean API:
  createGroup(), addExpense(), simplifyDebts(), printBalances()
```

### 4. Repository Pattern — GroupRepo

```
Problem: Decouple storage from business logic.
Solution: GroupRepo handles CRUD. In production: backed by DB. Here: HashMap.
```

---

## 10. Project Structure

```
_26_Splitwise/
├── enums/
│   └── SplitType.java
├── entities/
│   ├── User.java
│   ├── Group.java
│   ├── Expense.java
│   ├── Split.java
│   └── BalanceSheet.java
├── strategy/
│   ├── SplitStrategy.java (interface)
│   ├── EqualSplitStrategy.java
│   ├── PercentageSplitStrategy.java
│   └── SplitStrategyFactory.java
├── service/
│   ├── GroupService.java (facade)
│   ├── ExpenseService.java
│   ├── BalanceSheetService.java
│   └── SettleUpService.java
├── repository/
│   └── GroupRepo.java
├── Main.java
└── Splitwise_Design.md
```
