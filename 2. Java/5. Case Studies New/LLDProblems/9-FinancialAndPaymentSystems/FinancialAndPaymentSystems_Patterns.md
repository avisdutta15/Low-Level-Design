# Financial & Payment Systems -- Interview Revision Notes

Quick-reference patterns, approaches, and concurrency techniques extracted from:
Splitwise, PaymentGateway, OnlineStockExchange, DigitalWalletService.

---

## Table of Contents

- [1. Template Method -- Transaction Lifecycle](#1-template-method----transaction-lifecycle)
- [2. Payment Pipeline -- Strategy + Factory + Adapter + Chain](#2-payment-pipeline----strategy--factory--adapter--chain)
- [3. Order Book Matching Engine (Stock Exchange)](#3-order-book-matching-engine-stock-exchange)
- [4. Fund/Share Reservation Model](#4-fundshare-reservation-model)
- [5. Debt Simplification -- Greedy Heap Algorithm (Splitwise)](#5-debt-simplification----greedy-heap-algorithm-splitwise)
- [6. Idempotency -- Preventing Double-Processing](#6-idempotency----preventing-double-processing)
- [7. Lock Ordering -- Preventing Deadlocks](#7-lock-ordering----preventing-deadlocks)
- [8. Rollback on Partial Failure](#8-rollback-on-partial-failure)
- [9. Chain of Responsibility -- Fraud Detection](#9-chain-of-responsibility----fraud-detection)
- [10. Retry with Exponential Backoff](#10-retry-with-exponential-backoff)
- [11. Refund Logic](#11-refund-logic)
- [12. Observer -- Transaction Notifications](#12-observer----transaction-notifications)
- [13. When NOT to Use State Pattern](#13-when-not-to-use-state-pattern)
- [14. Concurrency Toolkit](#14-concurrency-toolkit)
- [15. Cross-Problem Pattern Matrix](#15-cross-problem-pattern-matrix)
- [16. Interview Approach (5-minute plan)](#16-interview-approach-5-minute-plan)

---

## 1. Template Method -- Transaction Lifecycle

DigitalWalletService uses Template Method for all transaction types:

```java
public abstract class Transaction {
    // Final -- subclasses cannot change the workflow order
    public final void process() {
        try {
            validate();              // abstract -- each type checks different things
            execute();               // abstract -- each type does different debit/credit
            updateStatus(SUCCESS);
        } catch (RuntimeException e) {
            updateStatus(FAILED);
            throw e;
        }
        notify();                    // fire observers
    }

    protected abstract void validate();
    protected abstract void execute();
}

// AddMoneyTransaction: validate wallet exists -> fundingStrategy.fund() -> wallet.credit()
// SendMoneyTransaction: validate both wallets + balance -> lock ordered debit/credit
// RefundTransaction: validate original SUCCESS + not REVERSED -> reverse the effect
```

**Why Template Method here?** The workflow (validate → execute → status → notify) is fixed. Only the validate/execute steps differ per transaction type. Adding a new type = new subclass, override 2 methods.

---

## 2. Payment Pipeline -- Strategy + Factory + Adapter + Chain

PaymentGateway combines 6 patterns in one pipeline:

```
1. Idempotency check (ConcurrentHashMap by orderId)
2. Factory creates PaymentMethod from PaymentType enum
3. Strategy: PaymentMethod.validate() -- format checks per method
   CardPayment: 16-digit number + expiry
   UPIPayment: user@bank format
4. Chain of Responsibility: FraudChecker
   AmountLimitRule -> VelocityRule -> BlacklistRule
5. Adapter: PaymentProvider.processPayment() -- wraps Stripe/Razorpay
6. RetryPolicy: exponential backoff on provider failure
7. Observer: notify MerchantNotifier + AuditLogger
```

```java
public PaymentResponse initiatePayment(PaymentRequest request) {
    // 1. Idempotency
    if (repository.findByOrderId(request.getOrderId()) != null)
        return existing;

    // 2. Factory + 3. Strategy (validate)
    PaymentMethod method = PaymentMethodFactory.create(request.getPaymentType());
    method.validate(request.getPaymentDetails());

    // 4. Chain of Responsibility (fraud)
    fraudChecker.check(transaction);

    // 5. Adapter + 6. Retry
    retryPolicy.execute(() -> provider.processPayment(transaction));

    // 7. Observer
    notifyObservers(transaction, PROCESSING, SUCCESS);
}
```

---

## 3. Order Book Matching Engine (Stock Exchange)

```java
// Two priority queues per stock symbol
PriorityQueue<Order> buyOrders;   // MAX-heap: highest bid first (tiebreak: earliest)
PriorityQueue<Order> sellOrders;  // MIN-heap: lowest ask first (tiebreak: earliest)

// Matching algorithm
synchronized (lock) {
    while (!buyOrders.isEmpty() && !sellOrders.isEmpty()) {
        Order buy = buyOrders.peek();
        Order sell = sellOrders.peek();

        // LIMIT: buy price must >= sell price. MARKET: always matches.
        if (buy.isLimit() && sell.isLimit() && buy.getPrice() < sell.getPrice()) break;

        double tradePrice = sell.getPrice();  // execute at seller's (maker's) price
        int tradeQty = Math.min(buy.getRemainingQty(), sell.getRemainingQty());

        // Collect trade records (settled OUTSIDE the lock to prevent deadlock)
        trades.add(new TradeRecord(buy, sell, tradePrice, tradeQty));

        // Update fill quantities
        buy.addFilled(tradeQty);
        sell.addFilled(tradeQty);
        if (buy.getRemainingQty() == 0) buyOrders.poll();
        if (sell.getRemainingQty() == 0) sellOrders.poll();
    }
}
// Settle trades outside lock: transfer cash/shares between accounts
```

**Key:** Per-OrderBook lock. Different symbols (AAPL vs GOOG) trade independently with zero contention.

---

## 4. Fund/Share Reservation Model

```
UserAccount:
  balance          -- available cash
  reservedBalance  -- reserved for pending buys
  portfolio        -- available shares (Map<symbol, qty>)
  reservedPortfolio -- reserved for pending sells

On BUY order:  balance -= cost, reservedBalance += cost
On SELL order: portfolio[symbol] -= qty, reservedPortfolio[symbol] += qty
On MATCH:      deduct from reserved, transfer to counterparty
On CANCEL:     release reservation back to available
```

This prevents over-spending/over-selling: available balance/portfolio only shows what's truly available.

---

## 5. Debt Simplification -- Greedy Heap Algorithm (Splitwise)

```java
// Step 1: compute net balance per user
Map<User, Double> netBalances = computeNetBalances(group);
// Alice: +70, Bob: -30, Charlie: -20, Dave: -20

// Step 2: separate into givers (positive) and receivers (negative)
PriorityQueue<Entry> givers = new PriorityQueue<>(byAmountDesc);    // Alice: 70
PriorityQueue<Entry> receivers = new PriorityQueue<>(byAmountDesc); // Bob: 30, Charlie: 20, Dave: 20

// Step 3: greedy loop
while (!givers.isEmpty() && !receivers.isEmpty()) {
    Entry giver = givers.poll();      // biggest creditor
    Entry receiver = receivers.poll(); // biggest debtor
    double amount = Math.min(giver.amount, receiver.amount);

    // Record: receiver pays giver this amount
    settlements.add(new Settlement(receiver.user, giver.user, amount));

    // Push remainder back
    if (giver.amount > amount) givers.add(new Entry(giver.user, giver.amount - amount));
    if (receiver.amount > amount) receivers.add(new Entry(receiver.user, receiver.amount - amount));
}

// Result: Alice gets 70 (Bob pays 30, Charlie pays 20, Dave pays 20) -- 3 transactions
// Without simplification: could be many more pairwise debts
```

---

## 6. Idempotency -- Preventing Double-Processing

```java
// Same pattern in PaymentGateway and DigitalWallet
private final Set<String> processedRequests = ConcurrentHashMap.newKeySet();

public Transaction processRequest(String requestId, ...) {
    if (!processedRequests.add(requestId)) {
        return existingTransaction;  // duplicate -- return without reprocessing
    }
    // ... process normally
}
```

**Why critical for financial systems:** Double-processing = double-charging. Network retries are common -- idempotency ensures safety.

---

## 7. Lock Ordering -- Preventing Deadlocks

```java
// Both StockExchange and DigitalWallet use this pattern
public void transfer(Wallet sender, Wallet receiver, double amount) {
    // Always lock lower userId first
    Wallet first = sender.getUserId().compareTo(receiver.getUserId()) < 0 ? sender : receiver;
    Wallet second = first == sender ? receiver : sender;

    synchronized (first) {
        synchronized (second) {
            sender.debit(amount);
            receiver.credit(amount);
        }
    }
}
```

**Without ordering:** `transfer(A→B)` locks A then B, `transfer(B→A)` locks B then A → deadlock.
**With ordering:** Both lock A first (lower ID), then B → no deadlock.

---

## 8. Rollback on Partial Failure

```java
// DigitalWallet: debit succeeds but credit fails
public void execute() {
    synchronized (first) {
        synchronized (second) {
            if (!sender.debit(amount)) throw new RuntimeException("Insufficient balance");
            try {
                receiver.credit(amount);
            } catch (RuntimeException e) {
                sender.credit(amount);  // ROLLBACK the debit
                throw e;
            }
        }
    }
}
```

---

## 9. Chain of Responsibility -- Fraud Detection

```java
public abstract class FraudRule {
    private FraudRule next;
    public FraudRule setNext(FraudRule next) { this.next = next; return next; }

    public void check(Transaction txn) {
        if (!passes(txn)) {
            throw new RuntimeException("Fraud: " + getReason());
        }
        if (next != null) next.check(txn);
    }
    protected abstract boolean passes(Transaction txn);
    protected abstract String getReason();
}

// Chain: AmountLimitRule(100K) -> VelocityRule(5/min) -> BlacklistRule
// New rule = new class + add to chain. Zero changes to existing rules.
```

---

## 10. Retry with Exponential Backoff

```java
public class RetryPolicy {
    private final int maxRetries;
    private final long initialDelayMs;
    private final double backoffMultiplier;

    public boolean execute(Supplier<Boolean> action) {
        long delay = initialDelayMs;
        for (int i = 1; i <= maxRetries; i++) {
            if (action.get()) return true;
            if (i < maxRetries) {
                Thread.sleep(delay);     // 100ms, 200ms, 400ms...
                delay *= backoffMultiplier;
            }
        }
        return false;  // all retries exhausted
    }
}
```

---

## 11. Refund Logic

```java
// DigitalWallet
public void executeRefund(Transaction original) {
    if (original.getStatus() != SUCCESS) throw ...;
    if (original.getStatus() == REVERSED) throw ...;

    switch (original.getType()) {
        case ADD_MONEY -> original.getWallet().debit(amount);     // reverse credit
        case SEND_MONEY -> {
            receiver.debit(amount);  // reverse credit to receiver
            sender.credit(amount);   // reverse debit from sender
        }
    }
    original.updateStatus(REVERSED);
}

// PaymentGateway -- delegates to provider
provider.processRefund(transaction);  // Stripe/Razorpay handles the actual refund
```

---

## 12. Observer -- Transaction Notifications

```java
// PaymentGateway: two observers
MerchantNotifier -> simulates HTTP callback to merchant.webhookUrl
AuditLogger      -> logs every status transition for compliance

// DigitalWallet: two observers
SMSNotifier  -> simulates SMS
PushNotifier -> simulates push notification

// StockExchange: two observer types
OrderObserver -> notified on order status changes (FILLED, CANCELLED)
PriceObserver -> notified on stock price changes (per-symbol subscription)
```

---

## 13. When NOT to Use State Pattern

All 4 problems explicitly argue against State Pattern for transaction/order status:

```
Transaction states have NO behavioral differences:
  PENDING.debit() doesn't do anything different from SUCCESS.debit()
  The Template Method / matching engine drives ALL transitions.
  
State Pattern is for when SAME ACTION behaves DIFFERENTLY per state:
  ATM: IdleState.insertCard() vs AuthenticatedState.insertCard()
  
Here: status is just a label. An enum suffices.
```

---

## 14. Concurrency Toolkit

```
Per-entity synchronized       Balance mutations (Wallet, UserAccount), bid acceptance (Auction)
Lock ordering by ID           Cross-entity transfers (Wallet-to-Wallet, Account-to-Account)
Per-OrderBook lock             Different symbols trade independently (StockExchange)
ConcurrentHashMap              All registries, idempotency maps
ConcurrentHashMap.newKeySet()  Processed request IDs (idempotency)
CopyOnWriteArrayList           Observers, transaction history
volatile                       Transaction status, order status
```

---

## 15. Cross-Problem Pattern Matrix

```
                 Splitwise  PaymentGateway  StockExchange  DigitalWallet
Template Method    -           -               -              Y
Strategy           Y(split)    Y(payment)      -              Y(funding)
Factory            Y           Y               -              Y
Adapter            -           Y(provider)     -              -
Chain of Resp.     -           Y(fraud)        -              -
Observer           -           Y               Y(2 types)     Y
Facade             Y           Y               Y              Y
Idempotency        -           Y               -              Y
Lock ordering      -           -               Y              Y
CAS                -           -               -              -
Retry/Backoff      -           Y               -              -
Heap algorithm     Y(debt)     -               Y(order book)  -
Refund             -           Y               -              Y
```

---

## 16. Interview Approach (5-minute plan)

```
1. Identify the domain:
   - "Payment gateway" -> Pipeline: validate -> fraud -> provider -> retry -> notify
   - "Stock exchange" -> Order book: buy max-heap + sell min-heap, matching engine
   - "Digital wallet" -> Template Method: validate -> execute -> status -> notify
   - "Splitwise" -> Split strategies + greedy heap debt simplification

2. Draw the entity model:
   - PaymentGateway: Request -> Transaction -> Provider -> Response
   - StockExchange: UserAccount -> Order -> OrderBook -> Trade
   - DigitalWallet: Wallet -> Transaction (3 types) -> FundingStrategy
   - Splitwise: Group -> Expense -> Split -> BalanceSheet

3. Code the core algorithm:
   - Gateway: sequential pipeline with early-exit on failure
   - Exchange: while (best buy >= best sell) -> trade at sell price
   - Wallet: Template Method (validate -> execute -> status -> notify)
   - Splitwise: net balances -> two heaps -> greedy settle

4. Add concurrency:
   - Lock ordering for cross-entity transfers (always lower ID first)
   - Per-OrderBook lock for independent symbols
   - Idempotency via ConcurrentHashMap.newKeySet()
   - synchronized for balance mutations

5. Mention: "Why not State Pattern? Status is a label driven by external logic.
   Template Method / matching engine controls transitions, not the status itself."
```
