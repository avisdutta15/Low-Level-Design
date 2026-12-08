# Payment Gateway -- LLD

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
A PaymentGateway is the central orchestrator that processes payments for merchants.
It sits between the merchant's application and external payment providers (Stripe,
Razorpay, bank APIs). It handles validation, fraud checks, provider routing,
retries, and status tracking.

Three actors:
  Merchant: integrates via API, initiates payments, receives callbacks.
  Customer: the payer. Owns payment details (card, UPI, wallet).
  PaymentProvider: external system (Stripe, Razorpay) that actually moves money.

Transaction lifecycle (enum state machine):
  INITIATED -> PROCESSING -> SUCCESS
                          -> FAILED
  SUCCESS -> REFUND_INITIATED -> REFUNDED
  
  Each transition is logged and observers are notified.
  Idempotency: same orderId cannot create two transactions.

Payment flow (the pipeline):
  1. Merchant calls gateway.initiatePayment(request)
  2. Gateway checks idempotency (duplicate orderId rejected)
  3. Factory creates PaymentMethod from request type (Card, UPI, NetBanking, Wallet)
  4. PaymentMethod.validate() -- format checks (card number, UPI ID, etc.)
  5. FraudChecker.check(transaction) -- rule-based chain (amount limit, velocity, blacklist)
  6. Provider.processPayment(transaction) -- external call to Stripe/Razorpay
  7. If provider fails -> RetryPolicy retries with exponential backoff
  8. Transaction status updated (SUCCESS/FAILED)
  9. Observers notified (MerchantNotifier callback, AuditLogger)
  10. Response returned to merchant

PaymentMethod (Strategy Pattern):
  Interface with validate() and getType().
  Concrete: CardPayment, UPIPayment, NetBankingPayment, WalletPayment.
  Each validates its own format (card number length, UPI ID format, etc.).
  Factory creates the right one based on PaymentType enum.

PaymentProvider (Adapter Pattern):
  Interface: processPayment(transaction), processRefund(transaction).
  Concrete: StripeProvider, RazorpayProvider.
  Each wraps a different external API behind a uniform interface.
  Gateway doesn't know which provider is being used -- just calls the interface.
  Switching from Stripe to Razorpay = swap the provider, zero gateway changes.

FraudChecker (Chain of Responsibility):
  A chain of fraud rules, each checks one thing:
    AmountLimitRule: reject if amount > configurable limit
    VelocityRule: reject if too many transactions in time window
    BlacklistRule: reject if customer/card is blacklisted
  Each rule either passes or rejects. If any rejects, transaction is FAILED.
  New rules = new class + add to chain. Zero changes to existing rules.

RetryPolicy:
  When a provider call fails (network error, timeout), retry with backoff.
  Configurable: maxRetries, initialDelayMs, backoffMultiplier.
  Exponential backoff: delay doubles each retry (100ms, 200ms, 400ms...).
  After all retries exhausted, transaction is FAILED.

Observer Pattern:
  TransactionObserver interface: onStatusChange(transaction, oldStatus, newStatus).
  MerchantNotifier: simulates callback to merchant's webhook URL.
  AuditLogger: logs every status transition for compliance/reconciliation.

Idempotency:
  ConcurrentHashMap<String, Transaction> indexed by orderId.
  If orderId already exists, return existing transaction (don't reprocess).
  Same pattern as ParkingLot's PaymentProcessor.

Interview approach:
  1. Start with Strategy (PaymentMethod) + Factory -- simplest piece
  2. Add Transaction with status lifecycle
  3. Add PaymentGateway as Facade (orchestrator)
  4. Add idempotency
  5. Add PaymentProvider (Adapter) -- show provider abstraction
  6. Add FraudChecker (Chain of Responsibility)
  7. Add RetryPolicy
  8. Add Observer (MerchantNotifier, AuditLogger)
  9. Add Refund support
  10. Discuss concurrency
```

---

## 2. Requirements

### Functional
1. Support multiple payment methods: Card, UPI, NetBanking, Wallet
2. Plug-and-play payment providers (Stripe, Razorpay) via Adapter
3. Validate payment details (card number, UPI ID format, etc.)
4. Fraud detection: amount limits, velocity checks, blacklist
5. Transaction lifecycle: INITIATED -> PROCESSING -> SUCCESS/FAILED
6. Idempotency: same orderId rejected on duplicate
7. Retry failed provider calls with exponential backoff
8. Refund support: SUCCESS -> REFUND_INITIATED -> REFUNDED
9. Observer notifications on status changes (merchant callback, audit log)
10. Transaction history per merchant

### Non-Functional
1. Open/Closed: new payment methods, providers, fraud rules = new classes
2. Thread-safe: concurrent payment processing
3. Idempotent: no double-charging
4. Extensible: add Crypto, BNPL in future without modifying core

---

## 3. Core Entities (Top-Down)

```
PaymentGateway (Facade -- orchestrates the full pipeline)
  |-- TransactionRepository
  |     +-- ConcurrentHashMap<String, Transaction> (orderId -> Transaction)
  |
  |-- PaymentMethodFactory
  |     +-- Creates: CardPayment, UPIPayment, NetBankingPayment, WalletPayment
  |
  |-- PaymentMethod (Strategy interface: validate, getType)
  |     |-- CardPayment (validates card number, expiry)
  |     |-- UPIPayment (validates UPI ID format)
  |     |-- NetBankingPayment (validates bank code)
  |     +-- WalletPayment (validates wallet ID)
  |
  |-- PaymentProvider (Adapter interface: processPayment, processRefund)
  |     |-- StripeProvider
  |     +-- RazorpayProvider
  |
  |-- FraudChecker (Chain of Responsibility)
  |     |-- AmountLimitRule (reject if > limit)
  |     |-- VelocityRule (reject if too many in time window)
  |     +-- BlacklistRule (reject if customer/card blacklisted)
  |
  |-- RetryPolicy (exponential backoff for provider failures)
  |
  +-- List<TransactionObserver> observers
        |-- MerchantNotifier (simulates webhook callback)
        +-- AuditLogger (logs every transition)

Entities: Transaction, Merchant, Customer, PaymentRequest, PaymentResponse
Enums: PaymentType (CARD, UPI, NET_BANKING, WALLET), TransactionStatus
```

---

## 4. Entity Details

### PaymentGateway (Facade)

| Field/Method | Description |
|---|---|
| `TransactionRepository repository` | Stores all transactions, enforces idempotency |
| `PaymentProvider provider` | External payment processor (Stripe/Razorpay) |
| `FraudChecker fraudChecker` | Head of fraud rule chain |
| `RetryPolicy retryPolicy` | Retry config for provider failures |
| `List<TransactionObserver> observers` | Status change listeners |
| `initiatePayment(request)` | Full pipeline: validate -> fraud -> provider -> status update |
| `initiateRefund(orderId)` | Refund pipeline: find txn -> provider.refund -> status update |

### Transaction

| Field/Method | Description |
|---|---|
| `String transactionId` | UUID -- unique per transaction |
| `String orderId` | Merchant's order ID -- used for idempotency |
| `double amount` | Payment amount |
| `String currency` | "INR", "USD" |
| `PaymentType paymentType` | CARD, UPI, NET_BANKING, WALLET |
| `Merchant merchant` | Who initiated |
| `Customer customer` | Who is paying |
| `TransactionStatus status` | INITIATED, PROCESSING, SUCCESS, FAILED, REFUND_INITIATED, REFUNDED |
| `long createdAtMs` | When created |
| `long updatedAtMs` | Last status change |
| `String failureReason` | Why it failed (nullable) |

```
Status transitions (enum state machine):
  INITIATED -> PROCESSING      (provider call started)
  PROCESSING -> SUCCESS        (provider confirmed)
  PROCESSING -> FAILED         (provider rejected or retries exhausted)
  SUCCESS -> REFUND_INITIATED  (refund requested)
  REFUND_INITIATED -> REFUNDED (refund confirmed by provider)
```

### Merchant

| Field/Method | Description |
|---|---|
| `String merchantId` | Unique ID |
| `String name` | Display name |
| `String apiKey` | For authentication (simplified) |
| `String webhookUrl` | Where to send status callbacks |

### Customer

| Field/Method | Description |
|---|---|
| `String customerId` | Unique ID |
| `String name` | Display name |
| `String email` | Contact email |

### PaymentRequest

| Field/Method | Description |
|---|---|
| `String orderId` | Merchant's order ID (idempotency key) |
| `double amount` | Amount to charge |
| `String currency` | Currency code |
| `PaymentType paymentType` | Which method |
| `Merchant merchant` | Who is charging |
| `Customer customer` | Who is being charged |
| `Map<String, String> paymentDetails` | Method-specific: cardNumber, upiId, etc. |

### PaymentResponse

| Field/Method | Description |
|---|---|
| `String transactionId` | Gateway's transaction ID |
| `String orderId` | Echo back merchant's order ID |
| `TransactionStatus status` | Current status |
| `String message` | Human-readable result |

### PaymentMethod (Strategy)

| Method | Description |
|---|---|
| `validate(paymentDetails)` | Check format of method-specific fields |
| `getType()` | Returns PaymentType |

```
Concrete implementations:
  CardPayment.validate():       card number = 16 digits, expiry = MM/YY
  UPIPayment.validate():        UPI ID matches user@bank pattern
  NetBankingPayment.validate():  bank code is non-empty
  WalletPayment.validate():     wallet ID is non-empty
```

### PaymentMethodFactory

| Method | Description |
|---|---|
| `create(paymentType)` | Returns the right PaymentMethod for the type |

### PaymentProvider (Adapter)

| Method | Description |
|---|---|
| `processPayment(transaction)` | Call external API, return success/failure |
| `processRefund(transaction)` | Call external refund API |

```
Why Adapter?
  Stripe API: stripe.charges.create(amount, currency, source)
  Razorpay API: razorpay.orders.create(amount, currency, receipt)
  
  Both do the same thing but with different APIs.
  PaymentProvider wraps them behind a uniform interface.
  Gateway calls provider.processPayment() -- doesn't know which provider.
  Switching providers = swap the concrete class. Zero gateway changes.
```

### FraudChecker (Chain of Responsibility)

| Field/Method | Description |
|---|---|
| `FraudRule next` | Next rule in chain |
| `check(transaction)` | Run this rule. If passes, delegate to next. If fails, return rejection. |

```
Rules:
  AmountLimitRule:  reject if amount > 100,000 (configurable)
  VelocityRule:     reject if customer has > 5 transactions in last 1 minute
  BlacklistRule:    reject if customer email is in blacklist set

Chain: AmountLimit -> Velocity -> Blacklist
  All pass -> transaction is clean
  Any fails -> FAILED with reason "Fraud: <rule name>"

Adding new rule = new class + add to chain. Zero changes to existing rules.
```

### RetryPolicy

| Field/Method | Description |
|---|---|
| `int maxRetries` | Max attempts (e.g., 3) |
| `long initialDelayMs` | First retry delay (e.g., 100ms) |
| `double backoffMultiplier` | Multiply delay each retry (e.g., 2.0) |
| `execute(action)` | Run action with retries. Returns result or throws after exhausting retries. |

```
Example: maxRetries=3, initialDelay=100ms, multiplier=2.0
  Attempt 1: call provider -> fails
  Wait 100ms
  Attempt 2: call provider -> fails
  Wait 200ms
  Attempt 3: call provider -> fails
  Wait 400ms
  Attempt 4 (last): call provider -> succeeds (or final failure)
```

### TransactionObserver

| Method | Description |
|---|---|
| `onStatusChange(transaction, oldStatus, newStatus)` | Called on every status transition |

```
Concrete:
  MerchantNotifier: simulates HTTP callback to merchant.webhookUrl
  AuditLogger: logs "[AUDIT] txnId | orderId | OLD -> NEW | timestamp"
```

### TransactionRepository

| Field/Method | Description |
|---|---|
| `ConcurrentHashMap<String, Transaction> byOrderId` | Idempotency: orderId -> Transaction |
| `save(transaction)` | Store transaction |
| `findByOrderId(orderId)` | Lookup for idempotency check |
| `findByMerchant(merchantId)` | Transaction history |

---

## 5. Interaction Flows

### Initiate Payment (happy path)

```
Merchant calls: gateway.initiatePayment(request)

1. Idempotency check: repository.findByOrderId(orderId)
   -> exists? Return existing transaction (no reprocessing)
   -> new? Continue.

2. Create Transaction (status = INITIATED)
   -> repository.save(transaction)

3. PaymentMethodFactory.create(request.paymentType)
   -> returns CardPayment / UPIPayment / etc.

4. paymentMethod.validate(request.paymentDetails)
   -> CardPayment: check 16-digit number + expiry format
   -> If invalid: status = FAILED, reason = "Invalid card number"
   -> Notify observers. Return.

5. fraudChecker.check(transaction)
   -> AmountLimitRule: 500 < 100,000 -> pass
   -> VelocityRule: 1st txn in window -> pass
   -> BlacklistRule: email not in list -> pass
   -> If any fails: status = FAILED, reason = "Fraud: <rule>"
   -> Notify observers. Return.

6. Update status: INITIATED -> PROCESSING
   -> Notify observers.

7. retryPolicy.execute(() -> provider.processPayment(transaction))
   -> Attempt 1: Stripe API call -> SUCCESS
   -> If fails: retry with backoff
   -> After all retries: FAILED

8. Update status: PROCESSING -> SUCCESS
   -> Notify observers:
      MerchantNotifier: "[CALLBACK] order=ORD123 status=SUCCESS"
      AuditLogger: "[AUDIT] txn=TXN-xxx | PROCESSING -> SUCCESS"

9. Return PaymentResponse(transactionId, orderId, SUCCESS, "Payment successful")
```

### Initiate Payment (fraud detected)

```
1-3: Same as happy path
4:   Validation passes
5:   FraudChecker:
     -> AmountLimitRule: 150,000 > 100,000 -> REJECT
     -> Transaction status = FAILED, reason = "Fraud: Amount exceeds limit"
     -> Observers notified
6:   Return PaymentResponse(txnId, orderId, FAILED, "Fraud: Amount exceeds limit")
```

### Initiate Payment (provider failure + retry)

```
1-6: Same as happy path (validation + fraud pass)
7:   retryPolicy.execute(provider.processPayment):
     Attempt 1: provider throws RuntimeException("Connection timeout")
     Wait 100ms
     Attempt 2: provider throws RuntimeException("Connection timeout")
     Wait 200ms
     Attempt 3: provider returns SUCCESS
8:   Status: PROCESSING -> SUCCESS
```

### Initiate Payment (all retries exhausted)

```
1-6: Same
7:   All 3 retries fail
8:   Status: PROCESSING -> FAILED, reason = "Provider failed after 3 retries"
```

### Duplicate Payment (idempotency)

```
Request 1: orderId = "ORD123" -> creates transaction, processes, SUCCESS
Request 2: orderId = "ORD123" -> repository.findByOrderId("ORD123") exists!
  -> Return existing transaction immediately. No reprocessing. No double charge.
```

### Refund

```
Merchant calls: gateway.initiateRefund("ORD123")

1. Find transaction by orderId
   -> Not found? Error.
   -> Status != SUCCESS? Error: "Can only refund successful transactions"

2. Update status: SUCCESS -> REFUND_INITIATED
   -> Notify observers.

3. provider.processRefund(transaction)
   -> Provider confirms refund

4. Update status: REFUND_INITIATED -> REFUNDED
   -> Notify observers:
      MerchantNotifier: "[CALLBACK] order=ORD123 status=REFUNDED"
      AuditLogger: "[AUDIT] txn=TXN-xxx | REFUND_INITIATED -> REFUNDED"

5. Return PaymentResponse(txnId, orderId, REFUNDED, "Refund processed")
```

---

## 6. Design Patterns

| Pattern | Where | Why |
|---------|-------|-----|
| **Strategy** | PaymentMethod: Card, UPI, NetBanking, Wallet | Each method validates differently. Same interface, pluggable. |
| **Factory** | PaymentMethodFactory.create(type) | Encapsulate which concrete class to instantiate. Open/Closed. |
| **Adapter** | PaymentProvider: StripeProvider, RazorpayProvider | Uniform interface over different external APIs. Swap providers freely. |
| **Chain of Responsibility** | FraudChecker: AmountLimit -> Velocity -> Blacklist | Each rule checks one thing. Add new rules without modifying existing. |
| **Observer** | TransactionObserver: MerchantNotifier, AuditLogger | Decouple status change handling from the gateway pipeline. |
| **Facade** | PaymentGateway.initiatePayment() | Single entry point hides the full pipeline (validate, fraud, provider, retry). |

### Why NOT State Pattern?

```
Transaction status is a simple enum state machine, not behavioral states.
The gateway decides transitions, not the transaction itself.
"PROCESSING" doesn't have different behavior than "INITIATED" --
the gateway pipeline drives the transitions sequentially.
Same reasoning as TrafficControlSystem -- display states, not behavioral states.
```

---

## 7. Concurrency

| Component | Mechanism | Why |
|---|---|---|
| `TransactionRepository.byOrderId` | `ConcurrentHashMap` | Thread-safe idempotency checks |
| `Transaction.status` | Updated inside gateway's synchronized block | Atomic status transitions |
| `FraudChecker (VelocityRule)` | Needs thread-safe transaction count per customer | `ConcurrentHashMap<customerId, List<timestamp>>` |
| `observers` | `CopyOnWriteArrayList` | Safe iteration during notification |
| `RetryPolicy` | Thread.sleep for backoff | Blocks the calling thread (acceptable for sync gateway) |

```
Thread safety model:
  Each payment request is processed synchronously on the calling thread.
  The gateway lock serializes status transitions for a single transaction.
  Multiple transactions for different orders can process concurrently
  (ConcurrentHashMap handles the idempotency check).
  VelocityRule needs its own synchronization for the per-customer counter.
```

### Project Structure
```
paymentgateway/
|-- entities/
|   |-- PaymentGateway.java            (Facade: orchestrates the full pipeline)
|   |-- Transaction.java               (status lifecycle, metadata)
|   |-- TransactionRepository.java     (ConcurrentHashMap, idempotency)
|   |-- Merchant.java                  (merchantId, name, apiKey, webhookUrl)
|   |-- Customer.java                  (customerId, name, email)
|   |-- PaymentRequest.java            (orderId, amount, type, details)
|   +-- PaymentResponse.java           (txnId, status, message)
|-- enums/
|   |-- PaymentType.java               (CARD, UPI, NET_BANKING, WALLET)
|   +-- TransactionStatus.java         (INITIATED, PROCESSING, SUCCESS, FAILED, REFUND_INITIATED, REFUNDED)
|-- method/
|   |-- PaymentMethod.java             (Strategy interface: validate, getType)
|   |-- CardPayment.java               (16-digit card + expiry validation)
|   |-- UPIPayment.java                (user@bank format validation)
|   |-- NetBankingPayment.java         (bank code validation)
|   |-- WalletPayment.java             (wallet ID validation)
|   +-- PaymentMethodFactory.java      (Factory: type -> concrete method)
|-- provider/
|   |-- PaymentProvider.java           (Adapter interface: processPayment, processRefund)
|   |-- StripeProvider.java            (simulates Stripe API)
|   +-- RazorpayProvider.java          (simulates Razorpay API)
|-- fraud/
|   |-- FraudRule.java                 (Chain of Responsibility: check + next)
|   |-- AmountLimitRule.java           (reject if > configurable limit)
|   |-- VelocityRule.java              (reject if > N txns in time window)
|   +-- BlacklistRule.java             (reject if customer is blacklisted)
|-- retry/
|   +-- RetryPolicy.java              (exponential backoff)
|-- observer/
|   |-- TransactionObserver.java       (interface: onStatusChange)
|   |-- MerchantNotifier.java          (simulates webhook callback)
|   +-- AuditLogger.java              (logs every transition)
+-- Main.java
```
