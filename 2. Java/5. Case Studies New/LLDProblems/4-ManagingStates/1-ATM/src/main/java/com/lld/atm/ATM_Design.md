# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  Atm (data entity - denomination counts, status enum, cash math)
    |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  CashHandler (Chain of Responsibility - denomination dispensing)
    +-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  Atm (data entity - denominations, status)
  |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  AtmState (interface - State Pattern)
  |     |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  IdleState
  |     |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  CardInsertedState
  |     |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  AuthenticatedState
  |     +-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  DispenseCashState
  |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  CashHandler (abstract - Chain of Responsibility)
  |     |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  TwoThousandHandler
  |     |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  FiveHundredHandler
  |     +-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  OneHundredHandler
  |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  CurrencyChainBuilder (wires the chain)
  |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  Transaction (recorded on successful dispense)
  +-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  IdleState           -> insertCard: store card, transition to CardInserted
  |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  CardInsertedState   -> enterPin: validate, transition to Authenticated
  |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  AuthenticatedState  -> selectOption: transition to DispenseCash
  +-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  enums/
|   +-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  AtmStatus.java
|-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  entities/
|   |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  Account.java
|   |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  Card.java
|   |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  Atm.java                   (data entity - denominations, status)
|   +-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  Transaction.java           (recorded on successful dispense)
|-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  chain/                         (V1 - mutate on unwind)
|   |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  CashHandler.java           (abstract)
|   |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  TwoThousandHandler.java
|   |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  FiveHundredHandler.java
|   |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  OneHundredHandler.java
|   +-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  CurrencyChainBuilder.java
|-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  chainv2/                       (V2 - plan then apply)
|   |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  CashHandlerV2.java         (abstract + static apply)
|   |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  DispensePlan.java          (immutable plan object)
|   |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  TwoThousandHandlerV2.java
|   |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  FiveHundredHandlerV2.java
|   |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  OneHundredHandlerV2.java
|   +-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  CurrencyChainBuilderV2.java
|-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  state/
|   |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  AtmState.java              (interface)
|   |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  IdleState.java
|   |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  CardInsertedState.java
|   |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  AuthenticatedState.java
|   |-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  DispenseCashState.java
|   +-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  AtmMachine.java            (behavioral controller)
|-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  repository/
|   +-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  AtmRepository.java
|-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  service/
|   +-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  AtmService.java            (admin - addAtm)
|-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  Main.java
+-- '-' * [Math]::Min(# ATM - LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Requirements](#2-requirements)
- [3. Domain Notes](#3-domain-notes)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Design Patterns Used](#6-design-patterns-used)
- [7. Cash Dispensing: V1 vs V2](#7-cash-dispensing-v1-vs-v2)
- [8. Interaction Flows](#8-interaction-flows)
- [9. Project Structure](#9-project-structure)
- [10. Interview Flow](#10-interview-flow)

---

## 1. Problem Statement

Design an ATM system where a user inserts a card, authenticates with a PIN, selects an operation (withdraw), and receives cash. The ATM must dispense the correct combination of denominations and enforce valid state transitions (can't dispense cash before entering PIN, etc.).

---

## 2. Requirements

### Functional
1. Insert card, authenticate with PIN, select operation, dispense cash, eject card
2. Dispense cash using available denominations (2000, 500, 100) - greedy largest-first
3. Reject if insufficient account balance or ATM can't make exact change
4. Invalid actions for the current state print an error (e.g., "Enter PIN first")
5. Record transactions (amount, ATM id, account, timestamp)
6. Admin can add ATMs to the system

### Non-Functional
1. Clear state transitions - no invalid operation can corrupt state
2. Extensible - new denominations or new states without modifying existing code
3. Separation: data entity (Atm) vs behavioral controller (AtmMachine)

---

## 3. Domain Notes

```
SETUP
  Admin creates ATMs with denomination counts (5x ₹2000, 5x ₹500, 20x ₹100).
  ATMs are stored in AtmRepository.
  A user has an Account (balance) and a Card (cardNumber, PIN, linked to Account).

USER FLOW (Happy Path)
  1. User approaches physical ATM -> system creates AtmMachine(atm, repository).
     AtmMachine starts in IdleState.
  2. user.insertCard(card)
     -> IdleState: stores card in machine, transitions to CardInsertedState.
  3. user.enterPin("123")
     -> CardInsertedState: validates PIN against card.
       Correct -> transitions to AuthenticatedState.
       Wrong -> ejects card, transitions back to IdleState.
  4. user.selectOption("WITHDRAW")
     -> AuthenticatedState: transitions to DispenseCashState.
  5. user.dispenseCash(1000)
     -> DispenseCashState: calls machine.deductBalance(1000):
       a. Check account balance >= 1000. If not -> "Insufficient Balance".
       b. Pass to currency chain (CoR): 2000 -> 500 -> 100.
          Chain calculates: 0x2000 + 2x500 + 0x100 = 1000. ✓
       c. Deduct denomination counts from ATM.
       d. Deduct 1000 from account balance.
       e. Record Transaction(atmId, accountNumber, 1000, newBalance, timestamp).
       f. Eject card -> transitions back to IdleState.

INVALID ACTIONS
  Each state only allows specific actions. Everything else prints an error:
    IdleState:          only InsertCard
    CardInsertedState:  only EnterPin, EjectCard
    AuthenticatedState: only SelectOption, EjectCard
    DispenseCashState:  only DispenseCash, EjectCard

ARCHITECTURE
  AtmMachine (behavioral controller - session state, state pattern, CoR chain)
    |--── Atm (data entity - denomination counts, status enum, cash math)
    |--── AtmState (State Pattern - IdleState, CardInsertedState, ...)
    |--── CashHandler (Chain of Responsibility - denomination dispensing)
    +--── AtmRepository (persistence)

WHY ATM AND ATMMACHINE ARE SEPARATE
  Atm = data entity. Denomination counts, status, ID. Stored in repository.
    Persistence-friendly. No session state. Easy to serialize.
  AtmMachine = behavioral controller. Holds transient state:
    current card, current state object, currency chain, transaction log.
    Session-scoped. Two users at different ATMs = two AtmMachine instances
    wrapping two different Atm entities.
  Same pattern as Account (entity) vs AccountController (behavior).
```

---

## 4. Core Entities (Top-Down)

```
AtmMachine (behavioral controller - user-facing)
  |--── Atm (data entity - denominations, status)
  |--── AtmState (interface - State Pattern)
  |     |--── IdleState
  |     |--── CardInsertedState
  |     |--── AuthenticatedState
  |     +--── DispenseCashState
  |--── CashHandler (abstract - Chain of Responsibility)
  |     |--── TwoThousandHandler
  |     |--── FiveHundredHandler
  |     +--── OneHundredHandler
  |--── CurrencyChainBuilder (wires the chain)
  |--── Transaction (recorded on successful dispense)
  +--── AtmRepository (stores/retrieves Atm entities)

AtmService (admin-facing - addAtm)
Card -> Account (user's card linked to bank account)

Enums:
  +--── AtmStatus (IDLE, CARD_INSERTED, AUTHENTICATED, DISPENSE_CASH)
```

---

## 5. Entity Details

### Atm (data entity)

| Field/Method | Description |
|---|---|
| `String id` | ATM identifier |
| `AtmStatus status` | Current status enum (synced by AtmMachine) |
| `int twoThousandCount` | ₹2000 notes available |
| `int fiveHundredCount` | ₹500 notes available |
| `int oneHundredCount` | ₹100 notes available |
| `getCashAvailable()` | Calculated: sum of all denominations × value |

### AtmMachine (behavioral controller)

| Field/Method | Description |
|---|---|
| `Atm atm` | The data entity being controlled |
| `AtmRepository repository` | For persisting status changes |
| `Card currentCard` | Transient - set on insertCard, cleared on eject |
| `AtmState currentState` | Current state object (State Pattern) |
| `CashHandler currencyChain` | Denomination chain (CoR) |
| `List<Transaction> transactionLog` | Recorded on successful dispense |
| `insertCard/enterPin/selectOption/dispenseCash/ejectCard` | Delegates to currentState |
| `setState(newState)` | Updates state + syncs AtmStatus enum to repository |
| `deductBalance(amount)` | Account check -> CoR chain -> deduct -> record transaction |

### Card / Account

| Field | Description |
|---|---|
| `Card.cardNumber` | Card identifier |
| `Card.pinNumber` | PIN for authentication |
| `Card.account` | Linked bank account |
| `Account.accountNumber` | Account identifier |
| `Account.availableBalance` | Current balance |

### Transaction

| Field | Description |
|---|---|
| `String id` | UUID (truncated) |
| `String atmId` | Which ATM processed this |
| `int accountNumber` | Which account was debited |
| `int amount` | Amount withdrawn |
| `int balanceAfter` | Account balance after withdrawal |
| `LocalDateTime timestamp` | When the transaction occurred |

---

## 6. Design Patterns Used

### 1. State Pattern - ATM State Transitions

```
Problem: ATM behavior depends entirely on its current state.
  InsertCard is valid in Idle, invalid in Authenticated.
  DispenseCash is valid in DispenseCashState, invalid everywhere else.
  If-else chains grow unmanageable: if (state == IDLE && action == INSERT_CARD) ...

Solution: Each state is a class implementing AtmState interface.
  AtmMachine delegates every action to currentState.
  Each state decides: execute the action OR print an error.

  AtmState (interface)
  |--── IdleState           -> insertCard: store card, transition to CardInserted
  |--── CardInsertedState   -> enterPin: validate, transition to Authenticated
  |--── AuthenticatedState  -> selectOption: transition to DispenseCash
  +--── DispenseCashState   -> dispenseCash: deduct + eject

Transition diagram:
  IDLE -> (insertCard) -> CARD_INSERTED -> (enterPin) -> AUTHENTICATED
    -> (selectOption "WITHDRAW") -> DISPENSE_CASH -> (dispenseCash) -> IDLE
  Any state -> (ejectCard) -> IDLE
  CardInsertedState -> (wrong PIN) -> ejectCard -> IDLE
```

### 2. Chain of Responsibility - Cash Dispensing

```
Problem: Dispensing cash requires trying denominations largest-first.
  Hardcoding the logic in one method works but isn't extensible.

Solution: Chain of handlers, each responsible for one denomination.
  TwoThousandHandler -> FiveHundredHandler -> OneHundredHandler
  Each handler: calculate how many notes I can contribute,
  pass remainder to next handler.

  Adding a new denomination (e.g., ₹200) = new handler class + insert in chain.
  Zero changes to existing handlers.
```

### 3. Repository Pattern - AtmRepository

```
Decouples storage from business logic.
In production: backed by DB. Here: HashMap.
```

---

## 7. Cash Dispensing: V1 vs V2

### V1 - Mutate on Unwind (current implementation)

```
Each handler passes remainder to next handler.
If the full chain succeeds, handlers mutate ATM state on the way back up.

  TwoThousandHandler.handle(atm, 3500)
    toDispense = 1, remaining = 1500
    -> FiveHundredHandler.handle(atm, 1500)
        toDispense = 3, remaining = 0
        canDispense = true
        -> atm.fiveHundredCount -= 3     <- mutates AFTER confirming
        -> returns true
    canDispense = true
    -> atm.twoThousandCount -= 1         <- mutates AFTER child returned true
    -> returns true

If any handler returns false, no handler above it mutates.
Safe because mutations only happen on the successful unwind path.
But implicit - if you add side effects (DB writes, hardware commands)
inside a handler, failure mid-chain requires explicit rollback.
```

### V2 - Two-Phase: Plan then Apply (chainv2 package)

```
Phase 1 - plan(): read-only. Each handler calculates its contribution,
  returns a DispensePlan (denomination -> count map). NO state mutated.

  TwoThousandHandlerV2.plan(atm, 3500)
    myPlan = {2000: 1}, remaining = 1500
    -> FiveHundredHandlerV2.plan(atm, 1500)
        myPlan = {500: 3}, remaining = 0
        -> return {500: 3}
    -> merge: {2000: 1, 500: 3}
    -> return merged plan (success=true)

Phase 2 - apply(): mutate ATM using the plan. Called ONCE, outside the chain.

  DispensePlan plan = chain.plan(atm, amount);
  if (plan.isSuccess()) {
      CashHandlerV2.apply(atm, plan);  // single atomic mutation
  }
  // If plan failed -> ATM was never touched. Nothing to roll back.

Why V2 is safer:
  - Chain is strictly read-only. Even with logging, metrics, external calls
    inside plan(), failure at any point is automatically safe.
  - Mutation happens in one place (apply), not spread across N handlers.
  - DispensePlan is an immutable data object - can be logged, audited, retried.
```

### Comparison

| | V1 (Mutate on Unwind) | V2 (Plan then Apply) |
|---|---|---|
| Mutation timing | During chain unwind | After chain, in one shot |
| Rollback needed? | No (mutations only on success path) | No (nothing to roll back) |
| Side-effect safety | Risky if handlers have side effects | Safe - plan is read-only |
| Complexity | Simpler | Slightly more code (DispensePlan) |
| Auditability | Can't inspect plan before applying | DispensePlan is inspectable |
| When to use | Simple cases, no external side effects | Production, hardware commands, DB |

---

## 8. Interaction Flows

### Withdraw Cash (Happy Path)

```
1. AtmMachine starts in IdleState
2. insertCard(card)
   -> IdleState: machine.setCard(card), setState(CardInsertedState)
3. enterPin("123")
   -> CardInsertedState: machine.validatePin("123") -> true
   -> setState(AuthenticatedState)
4. selectOption("WITHDRAW")
   -> AuthenticatedState: setState(DispenseCashState)
5. dispenseCash(1000)
   -> DispenseCashState: machine.deductBalance(1000)
     a. account.balance (2500) >= 1000 ✓
     b. currencyChain.handle(atm, 1000):
        TwoThousand: toDispense=0, remaining=1000 -> next
        FiveHundred: toDispense=2, remaining=0 -> success
        FiveHundred: atm.fiveHundredCount -= 2
        -> returns true
     c. account.balance = 2500 - 1000 = 1500
     d. transactionLog.add(Transaction(ATM1, 1234, 1000, 1500, now))
   -> machine.ejectCard()
   -> setState(IdleState)
```

### Wrong PIN

```
1. insertCard(card) -> CardInsertedState
2. enterPin("999")
   -> CardInsertedState: validatePin("999") -> false
   -> "Error: Incorrect PIN."
   -> ejectCard() -> setCard(null) -> IdleState
```

### Insufficient Balance

```
1. insertCard -> enterPin -> selectOption("WITHDRAW") -> DispenseCashState
2. dispenseCash(5000) with account.balance = 2500
   -> deductBalance: 2500 < 5000 -> "Insufficient Account Balance"
   -> ejectCard() -> IdleState
```

### ATM Can't Make Change

```
ATM has: 5x ₹2000, 0x ₹500, 0x ₹100
dispenseCash(500):
  TwoThousand: 500/2000 = 0, remaining=500 -> next
  FiveHundred: 0 available, remaining=500 -> next
  OneHundred: 0 available, remaining=500 -> no next -> false
-> "Error: ATM Insufficient Cash or No Suitable Denominations."
-> ejectCard()
```

---

## 9. Project Structure

```
com.lld.atm/
|--── enums/
|   +--── AtmStatus.java
|--── entities/
|   |--── Account.java
|   |--── Card.java
|   |--── Atm.java                   (data entity - denominations, status)
|   +--── Transaction.java           (recorded on successful dispense)
|--── chain/                         (V1 - mutate on unwind)
|   |--── CashHandler.java           (abstract)
|   |--── TwoThousandHandler.java
|   |--── FiveHundredHandler.java
|   |--── OneHundredHandler.java
|   +--── CurrencyChainBuilder.java
|--── chainv2/                       (V2 - plan then apply)
|   |--── CashHandlerV2.java         (abstract + static apply)
|   |--── DispensePlan.java          (immutable plan object)
|   |--── TwoThousandHandlerV2.java
|   |--── FiveHundredHandlerV2.java
|   |--── OneHundredHandlerV2.java
|   +--── CurrencyChainBuilderV2.java
|--── state/
|   |--── AtmState.java              (interface)
|   |--── IdleState.java
|   |--── CardInsertedState.java
|   |--── AuthenticatedState.java
|   |--── DispenseCashState.java
|   +--── AtmMachine.java            (behavioral controller)
|--── repository/
|   +--── AtmRepository.java
|--── service/
|   +--── AtmService.java            (admin - addAtm)
|--── Main.java
+--── ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
.Value.Length, 60)  ATM_Design.md
```

---

## 10. Interview Flow

```
1. "ATM: insert card -> PIN -> select option -> dispense -> eject"
2. State Pattern: each state is a class, AtmMachine delegates to current state
3. Transition diagram: IDLE -> CARD_INSERTED -> AUTHENTICATED -> DISPENSE_CASH -> IDLE
4. Chain of Responsibility: denomination handlers, largest-first
5. V1 vs V2: mutate-on-unwind vs plan-then-apply
6. Separation: Atm (data entity) vs AtmMachine (behavioral controller)
7. Transaction logging on successful dispense
```

### Quick Interview Cheat Sheet

| When interviewer says... | You respond with... |
|---|---|
| "How do you handle state transitions?" | State Pattern - each state is a class, invalid actions print error |
| "How do you dispense denominations?" | Chain of Responsibility - TwoThousand -> FiveHundred -> OneHundred |
| "What if the chain fails mid-way?" | V1: safe - mutations only on unwind. V2: plan-then-apply, no rollback needed |
| "Why separate Atm and AtmMachine?" | Atm = data (persistable). AtmMachine = session (current card, state, chain) |
| "How do you add a new denomination?" | New handler class + insert in chain. Zero changes to existing handlers |
| "How do you add balance inquiry?" | New state (BalanceInquiryState) + transition from AuthenticatedState |
