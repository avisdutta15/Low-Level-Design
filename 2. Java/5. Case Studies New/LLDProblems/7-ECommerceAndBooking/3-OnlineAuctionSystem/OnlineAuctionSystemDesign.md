# Online Auction System — LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Domain Notes](#2-domain-notes)
- [3. Requirements](#3-requirements)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Interaction Flows](#6-interaction-flows)
- [7. PlantUML Class Diagram](#7-plantuml-class-diagram)
- [8. Design Patterns](#8-design-patterns)
- [9. Concurrency](#9-concurrency)
- [10. Quick Reference — Interview Flow](#10-quick-reference--interview-flow)
- [11. Comparison with Previous Systems](#11-comparison-with-previous-systems)

---

## 1. Problem Statement

Design an online auction system where sellers list items, bidders place competing bids in real-time, auctions close after a time limit, and the highest bidder wins if they meet the reserve price — with thread-safe concurrent bidding.

---

## 2. Domain Notes

```
An AuctionSystem manages Users (sellers + bidders), Auctions, and Bids.
An Auction is created by a seller for an Item with a starting price, reserve price, and duration.
  Auction status: ACTIVE → SOLD (highest bid >= reserve) or UNSOLD.
  Time-bound: after endTime, no more bids accepted.
  ScheduledExecutorService auto-closes auctions when time expires.

A Bid must be higher than the current highest bid. First valid bid must be > starting price.
  Bidding is the critical concurrency point: synchronized on Auction's private lock.
  Inside the lock: check bid > currentHighest → accept → update highestBid.

Reserve price: minimum the seller will accept.
  Highest bid >= reserve → SOLD to winner. Below reserve → UNSOLD.
  Seller cannot bid on their own auction.

Observer: notify on auction creation, bid placed, outbid (previous leader), auction result.
Auto-close: ScheduledExecutorService fires closeAuction() at endTime.
```

---

## 3. Requirements

### Functional
1. Create auctions with item, starting price, reserve price, duration
2. Place bids — must be higher than current highest
3. Auto-close auctions after time expires
4. SOLD if highest bid >= reserve, UNSOLD otherwise
5. Prevent seller from bidding on own auction
6. Prevent bids on closed auctions
7. Notify bidders when outbid
8. View bid history for an auction
9. List active auctions

### Non-Functional
1. Thread-safe concurrent bidding — no double-acceptance, no corruption
2. Time-bound with scheduled auto-close
3. Observer notifications decoupled from bidding logic

---

## 4. Core Entities (Top-Down)

```
AuctionSystem (orchestrator)
  ├── Map<String, User> users
  ├── Map<String, Auction> auctions
  ├── List<AuctionObserver> observers
  ├── ScheduledExecutorService scheduler (auto-close)
  │
  ├── User (id, name, email — can be seller or bidder)
  ├── Item (id, name, description)
  ├── Auction (id, item, seller, prices, time, status, bids list, highestBid, private lock)
  └── Bid (id, bidderId, auctionId, amount, timestamp)
```

---

## 5. Entity Details

### Auction (the critical entity)

| Field/Method | Description |
|---|---|
| `String id` | UUID |
| `Item item` | What's being auctioned |
| `String sellerId` | Who created it |
| `double startingPrice` | Minimum first bid |
| `double reservePrice` | Minimum to sell (0 = no reserve) |
| `LocalDateTime startTime, endTime` | Time-bound |
| `volatile AuctionStatus status` | ACTIVE → SOLD or UNSOLD |
| `List<Bid> bids` | All accepted bids (synchronized access) |
| `Bid highestBid` | Current leader (nullable if no bids) |
| `Object lock` | Private lock for synchronized bid acceptance |
| `placeBid(Bid) → boolean` | synchronized: validate active + not expired + amount > highest → accept |
| `close()` | synchronized: if highest >= reserve → SOLD, else UNSOLD |
| `getBids() → List<Bid>` | synchronized defensive copy |

### Bid

| Field/Method | Description |
|---|---|
| `String id` | UUID |
| `String bidderId, auctionId` | Who bid on what |
| `double amount` | Bid amount |
| `LocalDateTime timestamp` | When placed |

---

## 6. Interaction Flows

### Create Auction
```
1. Validate seller exists
2. Create Auction(ACTIVE, startTime=now, endTime=now+duration)
3. Schedule auto-close: scheduler.schedule(() -> closeAuction(id), durationMinutes)
4. notify(AUCTION_CREATED)
```

### Place Bid
```
1. Validate bidder exists, auction exists, bidder != seller
2. Create Bid(bidderId, auctionId, amount)
3. auction.placeBid(bid):
   synchronized(lock) {
     if status != ACTIVE → false
     if now > endTime → false
     if no bids yet: amount must be > startingPrice
     if has bids: amount must be > highestBid.amount
     bids.add(bid), highestBid = bid → true
   }
4. If previous highest exists → notify(OUTBID, previousBidder)
5. notify(BID_PLACED)
```

### Auto-Close / Manual Close
```
1. Check status == ACTIVE (skip if already closed)
2. auction.close():
   synchronized(lock) {
     if highestBid != null && highestBid.amount >= reservePrice → SOLD
     else → UNSOLD
   }
3. If SOLD → notify(AUCTION_SOLD, winner)
4. If UNSOLD → notify(AUCTION_UNSOLD)
```

### Bid Race Condition
```
Thread A bids ₹500, Thread B bids ₹600, both see highestBid=₹400:

Thread A: synchronized(lock) → check 500 > 400 → true → highestBid = 500 → unlock
Thread B: synchronized(lock) → check 600 > 500 → true → highestBid = 600 → unlock

Both accepted in correct order. No corruption.
If Thread B had bid ₹450 instead:
Thread B: synchronized(lock) → check 450 > 500 → false → rejected
```

---

## 7. PlantUML Class Diagram

```plantuml
@startuml
skinparam classAttributeIconSize 0

class AuctionSystem {
    - users : ConcurrentHashMap
    - auctions : ConcurrentHashMap
    - observers : CopyOnWriteArrayList
    - scheduler : ScheduledExecutorService
    + createAuction(sellerId, item, startPrice, reservePrice, durationMin) : Auction
    + placeBid(bidderId, auctionId, amount) : Bid
    + closeAuction(auctionId)
    + getActiveAuctions() : List<Auction>
    + shutdown()
}

class User {
    - id : String
    - name : String
    - email : String
}

class Item {
    - id : String
    - name : String
    - description : String
}

class Auction {
    - id : String
    - item : Item
    - sellerId : String
    - startingPrice : double
    - reservePrice : double
    - startTime : LocalDateTime
    - endTime : LocalDateTime
    - status : volatile AuctionStatus
    - bids : List<Bid>
    - highestBid : Bid
    - lock : Object
    + placeBid(Bid) : boolean
    + close()
    + getBids() : List<Bid>
    + isExpired() : boolean
}

class Bid {
    - id : String
    - bidderId : String
    - auctionId : String
    - amount : double
    - timestamp : LocalDateTime
}

interface AuctionObserver {
    + onEvent(AuctionNotification)
}
class ConsoleAuctionObserver implements AuctionObserver

class AuctionNotification {
    - type : String
    - auctionId : String
    - message : String
}

enum AuctionStatus {
    ACTIVE
    CLOSED
    SOLD
    UNSOLD
}

AuctionSystem --> User : manages
AuctionSystem --> Auction : manages
AuctionSystem --> AuctionObserver : notifies
Auction --> Item : for
Auction --> Bid : accepts
Bid --> User : placed by

@enduml
```

---

## 8. Design Patterns

| Pattern | Where | Why |
|---------|-------|-----|
| **Synchronized** | Auction.placeBid() with private lock | Atomic bid validation + acceptance |
| **Observer** | AuctionObserver — bid placed, outbid, auction result | Decoupled notifications |
| **Scheduled Task** | ScheduledExecutorService auto-closes auctions | Time-bound auctions |

---

## 9. Concurrency

| Component | Mechanism | Why |
|---|---|---|
| `Auction.placeBid()` | `synchronized(lock)` — private lock | Atomic: check amount > highest → accept |
| `Auction.close()` | `synchronized(lock)` | Consistent read of highestBid for SOLD/UNSOLD |
| `Auction.getBids()` | `synchronized(lock)` + defensive copy | Safe iteration |
| `Auction.status` | `volatile` | External reads (getActiveAuctions filter) |
| users, auctions | ConcurrentHashMap | Thread-safe |
| observers | CopyOnWriteArrayList | Safe iteration |
| Auto-close | ScheduledExecutorService | Timer-based auction expiry |

### Why synchronized and not CAS?
Unlike seat locking (BookMyShow) where each seat is independent, bidding involves reading + comparing + updating the `highestBid` reference — a compound operation. CAS on `AtomicReference<Bid>` could work but would need a CAS loop with custom comparison logic. synchronized is simpler and correct.

---

## 10. Quick Reference — Interview Flow

```
1. "Online auction: sellers list items, bidders compete, time-bound, highest wins"
2. Entities: User, Item, Auction, Bid, AuctionStatus
3. Auction: startingPrice, reservePrice, endTime — ACTIVE until closed
4. Bid: must be > current highest — synchronized(lock) for atomic acceptance
5. Close: highest >= reserve → SOLD, else UNSOLD
6. Auto-close: ScheduledExecutorService fires at endTime
7. Seller cannot bid on own auction
8. Observer: OUTBID notification to previous leader, SOLD/UNSOLD result
9. Concurrent bidding: synchronized ensures no corruption, bids ordered correctly
10. Reserve price: seller's minimum — if not met, auction goes UNSOLD even with bids
```

---

## 11. Comparison with Previous Systems

| Concept | BookMyShow | Online Auction |
|---------|------------|----------------|
| Resource | Seat (binary: locked/booked) | Auction (competitive bidding) |
| Concurrency gate | AtomicReference CAS (lock-free) | synchronized (lock-based) |
| Time dimension | Lock TTL (5 min hold) | Auction duration (endTime) |
| Competition | First to lock wins | Highest bid wins |
| Auto-expiry | Scheduled lock cleanup | Scheduled auction close |
| Reserve/threshold | N/A | Reserve price — minimum to sell |
| Outbid notification | N/A | Observer notifies previous leader |
| New concepts | — | Competitive bidding, reserve price, time-bound close, outbid notifications |

### Project Structure
```
_18_OnlineAuction/
├── entities/
│   ├── AuctionSystem.java    (create, bid, close, auto-close scheduler)
│   ├── Auction.java          (synchronized placeBid/close, private lock)
│   ├── Bid.java              (amount, timestamp)
│   ├── Item.java             (what's auctioned)
│   └── User.java             (seller or bidder)
├── observer/
│   ├── AuctionObserver.java
│   ├── AuctionNotification.java
│   └── ConsoleAuctionObserver.java
├── enums/
│   └── AuctionStatus.java    (ACTIVE, CLOSED, SOLD, UNSOLD)
├── Main.java
└── OnlineAuction_Design.md
```
