# Online Stock Exchange -- LLD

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
A StockExchange is the central orchestrator.
Users trade stocks by placing orders (buy/sell).
An OrderBook per stock symbol matches buy and sell orders.

User Account:
  Each user has a cash balance and a portfolio (Map<String, Integer> of symbol -> quantity).
  Placing a BUY order: system validates sufficient cash, reserves the amount.
  Placing a SELL order: system validates sufficient stock quantity, reserves the shares.
  On match: reserved funds/shares are transferred. On cancel: reservation is released.

Order Types:
  MARKET order: execute immediately at the best available price.
    Buy market: matches against the lowest-priced sell.
    Sell market: matches against the highest-priced buy.
  LIMIT order: execute only at the specified price or better.
    Buy limit at Rs 100: only matches sells at Rs 100 or below.
    Sell limit at Rs 100: only matches buys at Rs 100 or above.
  Orders that can't be fully matched stay in the book as PENDING.

Order Lifecycle:
  PENDING: placed but not yet matched (or partially matched)
  PARTIALLY_FILLED: some quantity matched, rest still in book
  FILLED: fully matched
  CANCELLED: user cancelled a pending/partially filled order

OrderBook (one per stock symbol):
  Two priority queues:
    buyOrders:  max-heap by price (highest bid first). Tie-break: earliest timestamp.
    sellOrders: min-heap by price (lowest ask first). Tie-break: earliest timestamp.
  
  Matching logic (runs after every order placement):
    while (best buy price >= best sell price):
      match them: transfer min(buyQty, sellQty) shares at the sell price
      update quantities, statuses, accounts
      if either order is fully filled, remove from queue

  Price determination:
    The trade executes at the SELL order's price (the maker's price).
    This is standard for most exchanges -- the resting order's price is used.

  After each match:
    Update the stock's last traded price.
    Notify price subscribers.

Observer Pattern:
  OrderObserver: notified on order status changes (FILLED, PARTIALLY_FILLED, CANCELLED).
    ConsoleOrderNotifier: prints status updates to console.
  PriceObserver: notified when a stock's price changes (after a trade).
    ConsolePriceNotifier: prints price updates.

  Users subscribe to:
    - Their own orders (order status updates)
    - Specific stock symbols (price updates)

Validation:
  Before placing a BUY order:
    - Balance >= price * quantity (for limit) or estimated cost (for market)
    - Reserve the funds (deduct from available balance, add to reserved)
  Before placing a SELL order:
    - Portfolio has >= quantity of the symbol
    - Reserve the shares (deduct from available, add to reserved)
  On match: move from reserved to the counterparty
  On cancel: release reservation back to available

Interview approach:
  1. Entities: User (Account + Portfolio), Order, OrderBook, StockExchange
  2. Order types: MARKET vs LIMIT
  3. OrderBook with two priority queues (buy max-heap, sell min-heap)
  4. Matching engine: while (best buy >= best sell) -> trade
  5. Account validation + fund/share reservation
  6. Observer for order status + price updates
  7. Concurrency: per-OrderBook lock (different symbols trade independently)
  8. Cancel support
```

---

## 2. Requirements

### Functional
1. Each user has a cash balance and a portfolio of owned stocks
2. Support trading of multiple stock symbols
3. Allow limit and market orders (buy or sell)
4. Allow users to cancel pending (unmatched) orders
5. Notify users of order status updates (filled, partially filled, cancelled)
6. Users subscribe to stock price updates and receive notifications on trade
7. Validate orders before placement (sufficient funds for buy, sufficient shares for sell)

### Non-Functional
1. Thread-safe: concurrent order placement from multiple users
2. Modular: clear separation between accounts, orders, matching engine
3. Extensible: new order types (stop-loss), notification channels (SMS, email)
4. Simple interface: StockExchange.placeOrder() hides matching complexity

---

## 3. Core Entities (Top-Down)

```
StockExchange (Facade -- single entry point)
  |-- Map<String, OrderBook> orderBooks     (one per stock symbol)
  |-- Map<String, UserAccount> accounts     (user registry)
  |-- Map<String, Double> lastTradedPrice   (per symbol)
  |
  |-- OrderBook (per symbol -- the matching engine)
  |     |-- PriorityQueue<Order> buyOrders  (max-heap: highest price first)
  |     |-- PriorityQueue<Order> sellOrders (min-heap: lowest price first)
  |     +-- Object lock                    (per-book lock)
  |
  |-- Order
  |     |-- orderId, userId, symbol, side (BUY/SELL), type (MARKET/LIMIT)
  |     |-- price, quantity, filledQuantity
  |     +-- status (PENDING, PARTIALLY_FILLED, FILLED, CANCELLED)
  |
  |-- UserAccount
  |     |-- userId, name
  |     |-- balance, reservedBalance       (cash)
  |     +-- portfolio, reservedPortfolio   (shares)
  |
  +-- Observers
        |-- OrderObserver -> ConsoleOrderNotifier    (order status changes)
        +-- PriceObserver -> ConsolePriceNotifier    (stock price changes)

Enums: OrderSide (BUY, SELL), OrderType (MARKET, LIMIT), OrderStatus
```

---

## 4. Entity Details

### StockExchange (Facade)

| Field/Method | Description |
|---|---|
| `Map<String, OrderBook> orderBooks` | One OrderBook per stock symbol |
| `Map<String, UserAccount> accounts` | User registry |
| `Map<String, Double> lastTradedPrice` | Last trade price per symbol |
| `List<OrderObserver> orderObservers` | Order status listeners |
| `Map<String, List<PriceObserver>> priceObservers` | Per-symbol price listeners |
| `registerUser(id, name, initialBalance)` | Create user account |
| `addStock(userId, symbol, quantity)` | Add shares to user's portfolio (IPO/transfer) |
| `placeOrder(userId, symbol, side, type, price, qty)` | Validate -> reserve -> submit to OrderBook |
| `cancelOrder(orderId)` | Cancel pending order, release reservation |
| `subscribeToPriceUpdates(symbol, observer)` | Register for price notifications |
| `getLastTradedPrice(symbol)` | Current market price |

### OrderBook (per symbol -- the matching engine)

| Field/Method | Description |
|---|---|
| `String symbol` | Which stock |
| `PriorityQueue<Order> buyOrders` | Max-heap: highest bid first, then earliest |
| `PriorityQueue<Order> sellOrders` | Min-heap: lowest ask first, then earliest |
| `Object lock` | Per-book lock -- different symbols trade independently |
| `addOrder(order)` | Add to queue, run matching, return List<TradeRecord> (settled outside lock) |
| `cancelOrder(orderId)` | Remove from queue, return true if found |
| `matchOrders()` | While best buy >= best sell: collect trades into List<TradeRecord> |

```
Priority queue ordering:
  Buy orders:  highest price first (buyer willing to pay most gets matched first)
               tie-break: earliest timestamp (FIFO for same price)
  Sell orders: lowest price first (seller asking least gets matched first)
               tie-break: earliest timestamp

Matching algorithm:
  while (!buyOrders.isEmpty() && !sellOrders.isEmpty()) {
      Order buy = buyOrders.peek();
      Order sell = sellOrders.peek();
      
      // For LIMIT orders: buy price must >= sell price
      // For MARKET orders: always matches (price = counterparty's price)
      if (buy is LIMIT && sell is LIMIT && buy.price < sell.price) break;
      
      double tradePrice = sell.price;  // execute at seller's (maker's) price
      int tradeQty = min(buy.remainingQty, sell.remainingQty);
      
      // Execute trade: transfer shares and cash
      executeTrade(buy, sell, tradePrice, tradeQty);
      
      // Update order statuses
      if (buy.remainingQty == 0) { buyOrders.poll(); buy.status = FILLED; }
      else { buy.status = PARTIALLY_FILLED; }
      // same for sell
  }
```

### Order

| Field/Method | Description |
|---|---|
| `String orderId` | UUID |
| `String userId` | Who placed it |
| `String symbol` | Which stock |
| `OrderSide side` | BUY or SELL |
| `OrderType type` | MARKET or LIMIT |
| `double price` | Limit price (0 for MARKET -- matches at any price) |
| `int quantity` | Total quantity requested |
| `int filledQuantity` | How much has been matched so far |
| `OrderStatus status` | PENDING, PARTIALLY_FILLED, FILLED, CANCELLED |
| `long timestampMs` | When placed (for FIFO tie-breaking) |
| `double reservedCostPerUnit` | Actual reserved cost per unit at placement (for consistent settle/cancel) |
| `getRemainingQuantity()` | quantity - filledQuantity |

### UserAccount

| Field/Method | Description |
|---|---|
| `String userId` | Unique ID |
| `String name` | Display name |
| `double balance` | Available cash |
| `double reservedBalance` | Cash reserved for pending buy orders |
| `Map<String, Integer> portfolio` | Available shares per symbol |
| `Map<String, Integer> reservedPortfolio` | Shares reserved for pending sell orders |
| `reserveFunds(amount)` | Move from balance to reserved. Returns false if insufficient. |
| `releaseFunds(amount)` | Move from reserved back to balance (cancel). |
| `deductReservedFunds(amount)` | Remove from reserved (trade executed). |
| `addFunds(amount)` | Add to balance (proceeds from sell trade). |
| `reserveShares(symbol, qty)` | Move from portfolio to reserved. |
| `releaseShares(symbol, qty)` | Move from reserved back to portfolio (cancel). |
| `deductReservedShares(symbol, qty)` | Remove from reserved (trade executed). |
| `addShares(symbol, qty)` | Add to portfolio (bought shares). |

```
Fund flow for a BUY order:
  Place:   balance -= cost      reservedBalance += cost     (reservation)
  Match:   reservedBalance -= cost                          (funds spent)
           seller.balance += cost                           (seller gets paid)
  Cancel:  reservedBalance -= cost  balance += cost         (release)

Share flow for a SELL order:
  Place:   portfolio[sym] -= qty  reservedPortfolio[sym] += qty  (reservation)
  Match:   reservedPortfolio[sym] -= qty                          (shares sold)
           buyer.portfolio[sym] += qty                            (buyer gets shares)
  Cancel:  reservedPortfolio[sym] -= qty  portfolio[sym] += qty   (release)
```

### OrderObserver

| Method | Description |
|---|---|
| `onOrderUpdate(order)` | Fired on FILLED, PARTIALLY_FILLED, CANCELLED |

### PriceObserver

| Method | Description |
|---|---|
| `onPriceUpdate(symbol, newPrice)` | Fired after a trade changes the last traded price |

### Enums

```
OrderSide:   BUY, SELL
OrderType:   MARKET, LIMIT
OrderStatus: PENDING, PARTIALLY_FILLED, FILLED, CANCELLED
```

---

## 5. Interaction Flows

### Place a Limit Buy Order

```
User Alice: buy 10 shares of AAPL at Rs 150 (limit)

1. exchange.placeOrder("alice", "AAPL", BUY, LIMIT, 150, 10)

2. Validation:
   a. Account exists? Yes
   b. Sufficient funds? balance >= 150 * 10 = 1500? Yes
   c. Reserve: balance -= 1500, reservedBalance += 1500

3. Create Order(BUY, LIMIT, 150, 10, PENDING)

4. OrderBook("AAPL").addOrder(buyOrder):
   a. Add to buyOrders queue (max-heap by price)
   b. Run matchOrders()

5. matchOrders():
   Best sell in queue: sell 5 AAPL at Rs 145 (from Bob)
   150 >= 145 -> MATCH!
   tradePrice = 145 (sell price)
   tradeQty = min(10, 5) = 5

   Execute trade:
     Alice: reservedBalance -= 145*5 = 725. portfolio[AAPL] += 5
     Bob:   reservedPortfolio[AAPL] -= 5. balance += 725

   Alice's order: filledQty = 5, remaining = 5 -> PARTIALLY_FILLED
   Bob's order: filledQty = 5, remaining = 0 -> FILLED (removed from queue)

   Continue matching: next sell is 8 AAPL at Rs 148
   150 >= 148 -> MATCH!
   tradeQty = min(5, 8) = 5

   Execute trade:
     Alice: reservedBalance -= 148*5 = 740. portfolio[AAPL] += 5
     Bob2:  reservedPortfolio[AAPL] -= 5. balance += 740

   Alice's order: filledQty = 10, remaining = 0 -> FILLED

   Alice has leftover reserved funds: 1500 - 725 - 740 = 35 -> released back to balance

6. Notify observers:
   [ORDER] Alice's order FILLED (10 AAPL, avg price ~146.5)
   [ORDER] Bob's order FILLED
   [PRICE] AAPL last traded at Rs 148

7. Return orderId to caller
```

### Place a Market Buy Order

```
User wants to buy 5 AAPL at whatever price.
market order price = 0 (or MAX_VALUE) -- always matches the best sell.

matchOrders():
  Best sell: 10 AAPL at Rs 155
  MARKET buy always matches -> tradePrice = 155, tradeQty = 5
  Execute.
```

### Cancel Order

```
Alice has a pending buy order for 10 AAPL at Rs 150, 5 already filled.

exchange.cancelOrder(orderId):
1. Find order in OrderBook
2. Remove from buyOrders queue
3. Release reservation for REMAINING quantity:
   remaining = 10 - 5 = 5 shares worth = 5 * 150 = 750
   Alice: reservedBalance -= 750, balance += 750
4. Order status: CANCELLED
5. Notify observers
```

### No Match (order stays in book)

```
Alice places buy 10 AAPL at Rs 100 (limit).
Best sell in book: Rs 120.
100 < 120 -> no match.
Order stays in buyOrders queue as PENDING.
When someone later places a sell at Rs 100 or below, it will match.
```

---

## 6. Design Patterns

| Pattern | Where | Why |
|---------|-------|-----|
| **Observer** | OrderObserver (status updates), PriceObserver (price updates) | Decouple notifications from trading logic |
| **Strategy (implicit)** | MARKET vs LIMIT matching behavior | MARKET always matches, LIMIT checks price threshold |
| **Facade** | StockExchange.placeOrder() | Hides validation, reservation, OrderBook, matching |
| **Factory (implicit)** | Order creation with type-specific behavior | Could be explicit if order types grow |

### Why no State Pattern for Order?

```
Order status transitions are simple and linear:
  PENDING -> PARTIALLY_FILLED -> FILLED
  PENDING -> CANCELLED
  PARTIALLY_FILLED -> CANCELLED

No state has different "behavior" -- the matching engine drives transitions.
An enum + filledQuantity is sufficient.
```

---

## 7. Concurrency

| Component | Mechanism | Why |
|---|---|---|
| `OrderBook.lock` | `synchronized` per book | Different symbols trade independently. Per-book lock = maximum parallelism. |
| `UserAccount` | `synchronized` on account | Balance/portfolio updates must be atomic |
| `lastTradedPrice` | `ConcurrentHashMap` | Thread-safe reads from price subscribers |
| `orderObservers` | `CopyOnWriteArrayList` | Safe iteration during notification |
| `priceObservers` | `ConcurrentHashMap<String, CopyOnWriteArrayList>` | Per-symbol, thread-safe |
| `Order.status` | Updated inside OrderBook lock, settled outside | Trades collected inside lock, settled outside to prevent deadlock |

```
Why per-OrderBook lock (not global)?
  AAPL and GOOG trades are independent -- no shared state.
  A global lock would serialize ALL trades across ALL symbols.
  Per-book lock: AAPL and GOOG can trade simultaneously.
  Only orders for the SAME symbol need serialization.

Why lock on UserAccount?
  A user might have orders in multiple symbols.
  When a trade executes, both buyer's and seller's accounts are updated.
  Lock ordering: always lock lower userId first to prevent deadlock.
```

### Project Structure
```
onlinestockexchange/
|-- entities/
|   |-- StockExchange.java           (Facade: placeOrder, cancelOrder, subscribe)
|   |-- OrderBook.java               (per-symbol matching engine: two priority queues)
|   |-- Order.java                   (orderId, side, type, price, qty, status)
|   +-- UserAccount.java             (balance, portfolio, reserve/release/deduct)
|-- enums/
|   |-- OrderSide.java               (BUY, SELL)
|   |-- OrderType.java               (MARKET, LIMIT)
|   +-- OrderStatus.java             (PENDING, PARTIALLY_FILLED, FILLED, CANCELLED)
|-- observer/
|   |-- OrderObserver.java           (interface: onOrderUpdate)
|   |-- PriceObserver.java           (interface: onPriceUpdate)
|   |-- ConsoleOrderNotifier.java    (logs order status changes)
|   +-- ConsolePriceNotifier.java    (logs price updates)
+-- Main.java
```
