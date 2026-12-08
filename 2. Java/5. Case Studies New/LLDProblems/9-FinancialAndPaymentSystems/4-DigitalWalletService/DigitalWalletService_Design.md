# Digital Wallet Service -- LLD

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
A WalletService is the central orchestrator for digital wallet operations.
Each user has a Wallet with a balance.
Users can: add money (from external source), send money (to another wallet), get refunds.

Transaction Types:
  AddMoneyTransaction: external source (UPI/Card/NetBanking) -> wallet. Credits the wallet.
  SendMoneyTransaction: wallet A -> wallet B. Debits sender, credits receiver.
  RefundTransaction: reverses a previous successful transaction.

Transaction Lifecycle:
  PENDING -> SUCCESS     (happy path)
  PENDING -> FAILED      (validation/execution failure)
  SUCCESS -> REVERSED    (refund applied)

Template Method Pattern drives all transactions:
  1. validate()      -- check balance, check idempotency, check receiver exists
  2. execute()       -- debit/credit wallets (the step that differs per type)
  3. updateStatus()  -- PENDING -> SUCCESS or FAILED
  4. notify()        -- fire observers (SMS, Push)
  
  The skeleton (validate -> execute -> status -> notify) is fixed.
  Each transaction type overrides validate() and execute() with its own logic.
  This is the Template Method -- same workflow, different steps.

Funding Strategy (for AddMoney):
  FundingStrategy interface: fund(wallet, amount).
  UPIFunding, CardFunding, NetBankingFunding.
  Each simulates pulling money from an external source.
  Strategy is selected at request time, not hardcoded in the transaction.

Idempotency:
  Each request has a unique requestId.
  ConcurrentHashMap tracks processed requestIds.
  Duplicate requestId returns existing transaction without reprocessing.
  Same pattern as PaymentGateway.

Atomic debit/credit:
  For SendMoney: debit sender + credit receiver must be atomic.
  Lock both wallets in userId order (same as StockExchange) to prevent deadlock.
  If credit fails after debit succeeds, rollback the debit.

Refund:
  Find the original transaction by transactionId.
  Must be SUCCESS status and not already reversed.
  Reverse the effect: if it was an AddMoney, debit the wallet; if SendMoney, debit receiver + credit sender.
  Original transaction status -> REVERSED.

Transaction History:
  Each wallet maintains a list of its transactions (mini-statement).
  Sorted by time descending (latest first).
  Includes AddMoney, SendMoney (sent and received), Refund.

Observer Pattern:
  TransactionObserver: onTransactionComplete(transaction).
  SMSNotifier: simulates SMS notification.
  PushNotifier: simulates push notification.

Interview approach:
  1. Entities: Wallet, Transaction, WalletService
  2. Template Method: validate -> execute -> status -> notify
  3. Factory: create AddMoney/SendMoney/RefundTransaction
  4. Strategy: UPI/Card/NetBanking funding
  5. Observer: SMS, Push notifications
  6. Idempotency
  7. Lock ordering for transfers
  8. Refund with rollback
  9. Transaction history
```

---

## 2. Requirements

### Functional
1. Each user has a unique wallet with balance
2. Support wallet creation and balance inquiry
3. Add money to wallet via UPI, Card, or NetBanking
4. Send money from one wallet to another
5. Handle concurrent deposits and transfers without race conditions
6. Transaction lifecycle: PENDING -> SUCCESS/FAILED/REVERSED
7. Atomic debit/credit (no money disappears or duplicates)
8. Idempotency: retries should not cause double debit
9. Refund logic: if debit succeeds but credit fails, rollback
10. Transaction history (mini-statement per user, latest first)
11. Notify users on transaction completion (SMS, Push)

### Non-Functional
1. Thread-safe: concurrent transactions on the same wallet
2. Lock ordering: prevent deadlock on wallet-to-wallet transfers
3. Template Method: standard workflow, type-specific logic
4. Extensible: new transaction types, funding sources, notification channels

---

## 3. Core Entities (Top-Down)

```
WalletService (Facade -- orchestrates all operations)
  |-- Map<String, Wallet> wallets              (userId -> Wallet)
  |-- Set<String> processedRequests            (idempotency)
  |-- List<TransactionObserver> observers      (SMS, Push)
  |
  |-- TransactionFactory                       (creates the right Transaction subclass)
  |
  |-- Transaction (abstract -- Template Method)
  |     |-- AddMoneyTransaction                (external -> wallet)
  |     |-- SendMoneyTransaction               (wallet -> wallet)
  |     +-- RefundTransaction                  (reverses a previous transaction)
  |
  |-- FundingStrategy (Strategy interface for AddMoney)
  |     |-- UPIFunding
  |     |-- CardFunding
  |     +-- NetBankingFunding
  |
  +-- Wallet (userId, balance, transactionHistory)

Enums: TransactionType (ADD_MONEY, SEND_MONEY, REFUND), TransactionStatus (PENDING, SUCCESS, FAILED, REVERSED)
Observer: TransactionObserver -> SMSNotifier, PushNotifier
```

---

## 4. Entity Details

### Wallet

| Field/Method | Description |
|---|---|
| `String userId` | Owner |
| `double balance` | Current available balance |
| `List<Transaction> history` | All transactions involving this wallet (latest first) |
| `credit(amount)` | Add to balance. Returns true. |
| `debit(amount)` | Subtract from balance. Returns false if insufficient. |
| `getBalance()` | Current balance |
| `getMiniStatement(n)` | Last N transactions, sorted descending by time |

```
Wallet is intentionally simple -- just a balance holder.
All validation and orchestration lives in the Transaction subclasses.
The wallet doesn't know about transaction types or funding strategies.
```

### Transaction (abstract -- Template Method)

| Field/Method | Description |
|---|---|
| `String transactionId` | UUID |
| `String requestId` | Idempotency key |
| `TransactionType type` | ADD_MONEY, SEND_MONEY, REFUND |
| `double amount` | Transaction amount |
| `TransactionStatus status` | PENDING, SUCCESS, FAILED, REVERSED |
| `long timestampMs` | When created |
| `String description` | Human-readable summary |

```
Template Method -- the skeleton:
  public final void process() {
      validate();           // abstract -- each type checks different things
      execute();            // abstract -- each type does different debit/credit
      updateStatus(SUCCESS);
      notify();             // fire observers
  }
  
  If validate() or execute() throws, status = FAILED, notify, return.
  
  The final keyword prevents subclasses from changing the workflow order.
  They can only override validate() and execute().
```

### AddMoneyTransaction

| Field/Method | Description |
|---|---|
| `Wallet wallet` | Which wallet to credit |
| `FundingStrategy fundingStrategy` | How to pull money (UPI/Card/NetBanking) |
| `validate()` | Check wallet exists, amount > 0 |
| `execute()` | fundingStrategy.fund() -> wallet.credit(amount) |

### SendMoneyTransaction

| Field/Method | Description |
|---|---|
| `Wallet sender` | Who is sending |
| `Wallet receiver` | Who is receiving |
| `validate()` | Check both wallets exist, amount > 0, sender != receiver, sender has balance |
| `execute()` | Lock both wallets in userId order -> sender.debit(amount) -> receiver.credit(amount) |

```
Atomicity:
  Lock ordering: always lock lower userId first (same as StockExchange).
  If debit succeeds but credit fails (shouldn't happen, but defensively):
    Rollback: sender.credit(amount) to reverse the debit.
    Status = FAILED with reason.
```

### RefundTransaction

| Field/Method | Description |
|---|---|
| `Transaction originalTransaction` | The transaction being reversed |
| `validate()` | Original must be SUCCESS and not already REVERSED |
| `execute()` | Reverse the original: debit receiver, credit sender (or debit wallet for AddMoney refund) |

### FundingStrategy (Strategy interface)

| Method | Description |
|---|---|
| `fund(wallet, amount)` | Pull money from external source, credit wallet |
| `getName()` | "UPI", "Card", "NetBanking" |

```
Concrete:
  UPIFunding: simulates UPI pull. Always succeeds.
  CardFunding: validates card number format, simulates pull.
  NetBankingFunding: validates bank code, simulates pull.

Why Strategy?
  Each funding source has the same goal (get money into the wallet)
  but different validation and processing.
  Adding a new source (Crypto, BNPL) = new class. Zero changes to AddMoneyTransaction.
```

### TransactionFactory

| Method | Description |
|---|---|
| `createAddMoney(requestId, wallet, amount, fundingStrategy)` | Returns AddMoneyTransaction |
| `createSendMoney(requestId, sender, receiver, amount)` | Returns SendMoneyTransaction |
| `createRefund(requestId, originalTransaction)` | Returns RefundTransaction |

### TransactionObserver

| Method | Description |
|---|---|
| `onTransactionComplete(transaction)` | Fired after every transaction (success or failure) |

### Enums

```
TransactionType:   ADD_MONEY, SEND_MONEY, REFUND
TransactionStatus: PENDING, SUCCESS, FAILED, REVERSED
```

---

## 5. Interaction Flows

### Add Money (UPI)

```
walletService.addMoney(requestId, "alice", 500, new UPIFunding("alice@paytm"))

1. Idempotency: requestId not in processedRequests? Continue.
2. Factory creates AddMoneyTransaction
3. Template Method -- process():
   a. validate(): wallet exists, amount > 0
   b. execute(): UPIFunding.fund() -> wallet.credit(500)
   c. updateStatus(SUCCESS)
   d. notify(): SMSNotifier + PushNotifier
4. Add to wallet history
5. Add requestId to processedRequests
6. Return transaction
```

### Send Money

```
walletService.sendMoney(requestId, "alice", "bob", 200)

1. Idempotency check
2. Factory creates SendMoneyTransaction
3. Template Method -- process():
   a. validate(): both wallets exist, alice != bob, alice.balance >= 200
   b. execute():
      Lock wallets in userId order (alice < bob, so lock alice first):
        synchronized(alice) {
          synchronized(bob) {
            alice.debit(200)   // balance 500 -> 300
            bob.credit(200)    // balance 0 -> 200
          }
        }
   c. updateStatus(SUCCESS)
   d. notify()
4. Add to both wallets' history
5. Return transaction

If credit fails after debit (defensive):
   alice.credit(200)  // rollback
   status = FAILED
```

### Refund

```
walletService.refund(requestId, originalTransactionId)

1. Find original transaction. Must be SUCCESS, not REVERSED.
2. Factory creates RefundTransaction
3. Template Method -- process():
   a. validate(): original is SUCCESS, not REVERSED
   b. execute():
      If original was AddMoney: wallet.debit(amount)  // reverse the credit
      If original was SendMoney: receiver.debit(amount) + sender.credit(amount)
   c. Original transaction status -> REVERSED
   d. Refund transaction status -> SUCCESS
   e. notify()
4. Return refund transaction
```

### Duplicate Request (Idempotency)

```
walletService.addMoney("REQ-001", "alice", 500, funding)  // first time: processes
walletService.addMoney("REQ-001", "alice", 500, funding)  // duplicate: returns existing, no reprocessing
```

### Mini Statement

```
walletService.getMiniStatement("alice", 5)
-> Last 5 transactions, latest first:
   [2024-01-15 14:30] SEND_MONEY -Rs200 to bob (SUCCESS)
   [2024-01-15 14:25] ADD_MONEY +Rs500 via UPI (SUCCESS)
```

---

## 6. Design Patterns

| Pattern | Where | Why |
|---------|-------|-----|
| **Template Method** | Transaction.process(): validate -> execute -> status -> notify | Fixed workflow skeleton. Each transaction type overrides only the steps that differ. |
| **Strategy** | FundingStrategy: UPI, Card, NetBanking | Same goal (fund wallet), different implementations. Pluggable. |
| **Factory** | TransactionFactory.createXxx() | Centralized creation avoids if-else scattered everywhere. |
| **Observer** | TransactionObserver: SMSNotifier, PushNotifier | Decouple notifications from transaction logic. Add email = new class. |
| **Facade** | WalletService | Single entry point: addMoney, sendMoney, refund, getMiniStatement. |

### Why NOT State Pattern for TransactionStatus?

```
The reference suggests State Pattern for PENDING/SUCCESS/FAILED.
I disagree for this problem:

  Transaction states have NO behavioral differences:
    PENDING.debit() doesn't do anything different from SUCCESS.debit()
    The Template Method drives ALL transitions sequentially:
      process() { validate(); execute(); updateStatus(SUCCESS); notify(); }
    
  State Pattern is for when the SAME ACTION behaves DIFFERENTLY per state.
    ATM: IdleState.insertCard() vs AuthenticatedState.insertCard()
    VendingMachine: IdleState.insertMoney() vs CoffeeSelectedState.insertMoney()
    
  Here, there are no actions that behave differently based on transaction status.
  The status is just a label that the Template Method sets during its workflow.
  An enum is sufficient and simpler.

  The Template Method IS the state machine -- it controls the transition order.
```

### Why NOT Singleton for WalletService?

```
The reference uses Singleton for TransactionManager.
We avoid Singleton: it hides dependencies, makes testing harder, and prevents
running multiple instances (e.g., for partitioned wallets).
WalletService is a plain class -- the caller creates and injects it.
```

---

## 7. Concurrency

| Component | Mechanism | Why |
|---|---|---|
| `WalletService.wallets` | `ConcurrentHashMap` | Thread-safe wallet registry |
| `WalletService.processedRequests` | `ConcurrentHashMap.newKeySet()` | Thread-safe idempotency |
| `Wallet.balance` | Mutated inside synchronized(wallet) | Prevent concurrent debit/credit corruption |
| `SendMoney lock ordering` | Lock lower userId first | Prevent deadlock on A->B and B->A transfers |
| `observers` | `CopyOnWriteArrayList` | Safe iteration during notification |
| `Wallet.history` | Synchronized list or CopyOnWriteArrayList | Thread-safe append |

```
Lock ordering for SendMoney (same pattern as StockExchange):
  Thread 1: Alice sends to Bob   -> lock(alice) -> lock(bob)
  Thread 2: Bob sends to Alice   -> lock(alice) -> lock(bob)  (NOT lock(bob) first!)
  
  Both threads lock in the same order (alphabetically by userId).
  No deadlock possible.

Why not lock the entire WalletService?
  AddMoney to Alice and AddMoney to Bob are independent.
  A global lock would serialize them unnecessarily.
  Per-wallet locking allows maximum parallelism.
```

### Project Structure
```
digitalwalletservice/
|-- entities/
|   |-- WalletService.java              (Facade: addMoney, sendMoney, refund, miniStatement)
|   |-- Wallet.java                     (userId, balance, history)
|   +-- TransactionFactory.java         (creates AddMoney/SendMoney/Refund transactions)
|-- transaction/
|   |-- Transaction.java                (abstract Template Method: process -> validate -> execute -> notify)
|   |-- AddMoneyTransaction.java        (external source -> wallet credit)
|   |-- SendMoneyTransaction.java       (wallet debit + wallet credit, lock ordering)
|   +-- RefundTransaction.java          (reverses a previous transaction)
|-- funding/
|   |-- FundingStrategy.java            (Strategy interface: fund, getName)
|   |-- UPIFunding.java
|   |-- CardFunding.java
|   +-- NetBankingFunding.java
|-- enums/
|   |-- TransactionType.java            (ADD_MONEY, SEND_MONEY, REFUND)
|   +-- TransactionStatus.java          (PENDING, SUCCESS, FAILED, REVERSED)
|-- observer/
|   |-- TransactionObserver.java        (interface: onTransactionComplete)
|   |-- SMSNotifier.java
|   +-- PushNotifier.java
+-- Main.java
```
