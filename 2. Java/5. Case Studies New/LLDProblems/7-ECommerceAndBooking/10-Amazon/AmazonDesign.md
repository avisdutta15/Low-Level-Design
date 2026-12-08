# Amazon E-Commerce System — LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Domain Notes](#2-domain-notes)
- [3. Requirements](#3-requirements)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Search](#6-search)
- [7. Observer](#7-observer)
- [8. Payment](#8-payment)
- [9. Interaction Flows](#9-interaction-flows)
- [10. Design Patterns](#10-design-patterns)
- [11. Concurrency](#11-concurrency)
- [12. Quick Reference — Interview Flow](#12-quick-reference--interview-flow)
- [13. Comparison — Everything Combined](#13-comparison--everything-combined)

---

## 1. Problem Statement

Design an Amazon-like e-commerce system with a product catalog, multi-warehouse inventory, product search with filters, shopping cart, order processing with stock reservation and rollback, payment, and order lifecycle tracking.

---

## 2. Domain Notes

```
Amazon is the culmination — combines Inventory, Shopping Cart, Food Delivery, and Search patterns.

An AmazonSystem manages a ProductCatalog, Customers, Warehouses, and Orders.
A ProductCatalog holds Products searchable by various filters (name, category, price range, rating).
  Search uses the same filter-chain/Criteria pattern from Library's BookSearchService.
A Product has SKU, name, description, price, category, and rating.
  Stock is NOT on the Product — it's per-warehouse (reuse from Inventory system).
A Customer has an address and a ShoppingCart (one cart per customer).
A ShoppingCart holds CartItems (product + quantity).
  Cart validates stock across all warehouses on add. Quantities aggregate.
  Cart is cleared after successful order placement.
An Order is placed from a cart:
  1. Find nearest warehouse that can fulfill all items
  2. Reserve stock for each item (CAS loop) — with rollback on failure
  3. Process payment — with rollback on failure
  4. Create Order with OrderItems (price locked at purchase time)
  5. Clear cart
OrderItem stores priceAtPurchase — protects against price changes after order.
Order has a state machine: PLACED → CONFIRMED → SHIPPED → DELIVERED, CANCELLED
  synchronized transition (same as Food Delivery).
Cancel releases stock back to warehouse.

Key combination of previous systems:
  - Inventory system → stock per warehouse, CAS reserve/release
  - Shopping Cart → cart with validation + aggregation
  - Library → product search with composable filters
  - Food Delivery → order state machine + observer notifications
  - Library borrow → multi-item reservation with rollback
```

---

## 3. Requirements

### Functional
1. Product catalog with search by name, category, price range, rating
2. Multi-warehouse inventory with stock per product
3. Shopping cart per customer — add, remove, aggregate, validate stock
4. Place order: cart → find warehouse → reserve stock (CAS) → pay → confirm
5. Rollback stock if any reservation or payment fails
6. Price locked at purchase time (OrderItem.priceAtPurchase)
7. Order lifecycle: PLACED → CONFIRMED → SHIPPED → DELIVERED
8. Cancel order: release stock, only before SHIPPED
9. Observer: customer notified on order state changes

### Non-Functional
1. Thread-safe: concurrent orders don't over-sell stock
2. StockEntry.reserveStock() — CAS loop on AtomicInteger
3. Order.transition() — synchronized for atomic state change
4. Extensible: new search filters, payment modes, warehouse strategies

---

## 4. Core Entities (Top-Down)

```
AmazonSystem (orchestrator)
  ├── Map<String, Product> catalog
  │     └── ProductSearchService (filter-chain search)
  ├── Map<String, Customer> customers
  │     └── Customer has ShoppingCart
  │           └── Map<String, CartItem> (productId → CartItem)
  ├── Map<String, Warehouse> warehouses
  │     └── Map<String, StockEntry> stock (productId → AtomicInteger)
  ├── Map<String, Order> activeOrders
  ├── List<Order> orderHistory
  ├── List<OrderObserver> observers
  │
  ├── Product (sku, name, description, price, category, rating)
  ├── CartItem (product, quantity)
  ├── ShoppingCart (items, addItem, removeItem, getTotal, clear)
  ├── Order (id, customer, items, warehouse, status, total, timestamps)
  │     └── OrderItem (product, quantity, priceAtPurchase)
  ├── Warehouse (id, name, location, stock map)
  │     └── StockEntry (productId, AtomicInteger quantity)
  └── Location (lat, lng)
```

---

## 5. Entity Details

### AmazonSystem

| Field/Method | Description |
|---|---|
| `addProduct(Product)` | Add to catalog |
| `addStock(warehouseId, productId, qty)` | Add stock at warehouse |
| `search(SearchCriteria) → List<Product>` | Filter-chain search |
| `addToCart(customerId, productId, qty)` | Validate stock across warehouses → add to cart |
| `removeFromCart(customerId, productId)` | Remove from cart |
| `placeOrder(customerId, paymentMode) → Order` | Cart → find warehouse → reserve → pay → confirm → clear cart |
| `shipOrder(orderId)` | CONFIRMED → SHIPPED |
| `deliverOrder(orderId)` | SHIPPED → DELIVERED |
| `cancelOrder(orderId)` | Release stock → CANCELLED |

### Product

| Field/Method | Description |
|---|---|
| `String sku` | Unique identifier |
| `String name, description` | Display info |
| `double price` | Current price |
| `String category` | "Electronics", "Books", "Clothing" |
| `double rating` | Average rating |

### Warehouse

| Field/Method | Description |
|---|---|
| `String id, name` | Identity |
| `Location location` | For nearest-warehouse selection |
| `Map<String, StockEntry> stock` | ConcurrentHashMap — productId → StockEntry |
| `addStock(productId, qty)` | computeIfAbsent + addAndGet |
| `reserveStock(productId, qty) → boolean` | CAS loop: decrement if >= qty |
| `releaseStock(productId, qty)` | addAndGet (for rollback/cancel) |
| `getStock(productId) → int` | Current quantity |

### StockEntry

| Field/Method | Description |
|---|---|
| `AtomicInteger quantity` | CAS-safe stock count |
| `reserveStock(qty) → boolean` | CAS loop — same pattern as Book.tryBorrow() |
| `releaseStock(qty)` | addAndGet — atomic increment |

### Customer

| Field/Method | Description |
|---|---|
| `String id, name, address` | Identity |
| `Location location` | For nearest warehouse selection |
| `ShoppingCart cart` | One per customer, created in constructor |

### ShoppingCart

| Field/Method | Description |
|---|---|
| `Map<String, CartItem> items` | ConcurrentHashMap — productId → CartItem |
| `addItem(Product, qty)` | Aggregate if exists |
| `removeItem(productId)` | Remove entirely |
| `getTotal() → double` | Sum of item subtotals |
| `isEmpty() → boolean` | Check before placeOrder |
| `clear()` | Empty after successful order |

### CartItem

| Field/Method | Description |
|---|---|
| `Product product` | What |
| `int quantity` | How many (mutable — aggregate on re-add) |
| `getSubtotal()` | price × quantity |

### Order (state machine)

| Field/Method | Description |
|---|---|
| `String id` | UUID |
| `Customer customer` | Who ordered |
| `List<OrderItem> items` | Snapshot — price locked at purchase |
| `Warehouse warehouse` | Which warehouse fulfills |
| `volatile OrderStatus status` | PLACED → CONFIRMED → SHIPPED → DELIVERED, CANCELLED |
| `double total` | Total at time of purchase |
| `synchronized transition(expected, next)` | Atomic state change |

### OrderItem (price locked at purchase)

| Field/Method | Description |
|---|---|
| `Product product` | What |
| `int quantity` | How many |
| `double priceAtPurchase` | Locked from product.getPrice() at order time |
| `getSubtotal()` | priceAtPurchase × quantity |

### SearchCriteria (fluent setters)

| Field/Method | Description |
|---|---|
| `String name` | Partial match, case-insensitive |
| `String category` | Exact match |
| `Double minPrice, maxPrice` | Price range |
| `Double minRating` | Minimum rating |
| Null fields ignored (match-all) | |

---

## 6. Search

```java
ProductSearchService.search(catalog, criteria):
  for each product in catalog:
    if name set and doesn't contain → skip
    if category set and doesn't match → skip
    if minPrice set and price < min → skip
    if maxPrice set and price > max → skip
    if minRating set and rating < min → skip
    add to results
  return results
```

Same filter-chain pattern as Library's BookSearchService. Adding a new filter = one new field + one new `if`.

---

## 7. Observer

```
OrderObserver (interface)
├── onEvent(OrderNotification)

OrderNotification
├── String orderId
├── String message

Concrete:
├── SMSOrderObserver — prints SMS at every state change

AmazonSystem fires:
├── Order confirmed (after payment)
├── Order shipped
├── Order delivered
├── Order cancelled
```

---

## 8. Payment

```
PaymentModeStrategy (interface)
├── pay(amount) → PaymentResult
│
├── UPIPayment
├── CardPayment

Payment happens during placeOrder.
If payment fails → all reserved stock is released (rollback).
```

---

## 9. Interaction Flows

### Search Products
```
1. search(criteria) → filter catalog by name/category/price/rating
2. Return matching products
```

### Add to Cart
```
1. addToCart(customerId, productId, qty):
   a. Validate product exists
   b. Calculate total stock across ALL warehouses
   c. If product already in cart: check (existing qty + new qty) <= total stock
   d. If new: check qty <= total stock
   e. Add/aggregate in cart
```

### Place Order (Cart → Reserve → Pay → Confirm)
```
1. placeOrder(customerId, paymentMode):
   a. Get customer's cart — must not be empty
   b. findFulfillingWarehouse(cart, customerLocation):
      — For each warehouse (sorted by distance to customer):
        can it fulfill ALL items? (stock >= qty for each)
      — Return nearest that can
   c. Reserve stock with rollback:
      reserved = []
      for each CartItem:
        if warehouse.reserveStock(productId, qty) → reserved.add(item)
        else → rollback ALL reserved → throw "Insufficient stock"
   d. Create OrderItems (lock in priceAtPurchase)
   e. Calculate total
   f. Process payment:
      if FAILED → release ALL stock → throw "Payment failed"
   g. Order: PLACED → CONFIRMED
   h. Clear customer's cart
   i. notify(ORDER_CONFIRMED)
   j. Return Order
```

### Ship + Deliver
```
shipOrder(orderId):    CONFIRMED → SHIPPED → notify
deliverOrder(orderId): SHIPPED → DELIVERED → move to history → notify
```

### Cancel Order
```
cancelOrder(orderId):
  — Only from PLACED / CONFIRMED (not SHIPPED/DELIVERED)
  — Release stock for each OrderItem back to warehouse
  — CANCELLED → notify
```

### Stock Reservation with Rollback
```
Reserve item A ✓ → Reserve item B ✓ → Reserve item C ✗
  → Release B → Release A → throw "Insufficient stock for C"

All reserved → Payment fails
  → Release C → Release B → Release A → throw "Payment failed"
```

### Sequence Diagram
```
Customer        AmazonSystem           Warehouse        Payment
  │                  │                    │                │
  │ addToCart()      │                    │                │
  │─────────────────>│ validate stock     │                │
  │                  │───────────────────>│                │
  │ OK               │                    │                │
  │<─────────────────│                    │                │
  │                  │                    │                │
  │ placeOrder()     │                    │                │
  │─────────────────>│                    │                │
  │                  │ findWarehouse()    │                │
  │                  │                    │                │
  │                  │ reserveStock(A) ✓  │                │
  │                  │───────────────────>│                │
  │                  │ reserveStock(B) ✓  │                │
  │                  │───────────────────>│                │
  │                  │                    │                │
  │                  │ pay(total)         │                │
  │                  │────────────────────────────────────>│
  │                  │ PaymentResult ✓    │                │
  │                  │<────────────────────────────────────│
  │                  │                    │                │
  │                  │ PLACED → CONFIRMED │                │
  │                  │ clear cart         │                │
  │ Order            │                    │                │
  │<─────────────────│                    │                │
  │                  │                    │                │
  │ [SMS] Confirmed  │                    │                │
  │<─────────────────│                    │                │
```

---

## 10. Design Patterns

| Pattern | Where | Reused from |
|---------|-------|-------------|
| **Filter/Criteria** | SearchCriteria + ProductSearchService | Library (BookSearchService) |
| **Strategy** | PaymentModeStrategy (UPI, Card) | All previous systems |
| **Observer** | OrderObserver — notify on state changes | All previous systems |
| **State Machine** | OrderStatus with synchronized transition | Food Delivery |
| **CAS** | StockEntry.reserveStock() | Inventory |
| **Compensation/Rollback** | Multi-item reservation + payment failure | Library (borrow rollback) |

---

## 11. Concurrency

| Component | Mechanism | Why |
|---|---|---|
| `StockEntry.reserveStock()` | CAS loop on AtomicInteger | Lock-free stock reservation |
| `StockEntry.releaseStock()` | addAndGet | Atomic release |
| `Warehouse.stock` | ConcurrentHashMap + computeIfAbsent | Thread-safe stock map |
| `Order.transition()` | `synchronized(this)` | Atomic state change |
| `Order.status` | `volatile` | External reads |
| `ShoppingCart.items` | ConcurrentHashMap | Safe for concurrent API calls |
| customers, warehouses, catalog, activeOrders | ConcurrentHashMap | Thread-safe |
| orderHistory, observers | CopyOnWriteArrayList | Safe iteration |

### Multi-item reservation — rollback pattern
```
Reserve A ✓ → Reserve B ✓ → Reserve C ✗
  → Release B → Release A → throw
Same compensation pattern as Library borrow (member + book),
but extended to N items.
```

### Payment failure rollback
```
All stock reserved → payment fails → release all stock
Same as Library returnBook payment failure rollback.
```

### Price locking
```
OrderItem stores priceAtPurchase = product.getPrice() at order time.
Product price can change after order — doesn't affect the order.
No concurrency issue — it's a snapshot, not a live reference.
```

### Cart stock validation vs actual reservation
```
addToCart: checks total stock across ALL warehouses (snapshot, not reserved)
placeOrder: reserves stock at ONE warehouse (CAS, actually decrements)

Between addToCart and placeOrder, stock may have changed.
The CAS in reserveStock handles this — if stock is gone, reservation fails with rollback.
Cart validation is an optimistic early check, not a guarantee.
```

---

## 12. Quick Reference — Interview Flow

```
1. "Amazon: product catalog, search, cart, multi-warehouse inventory, order processing"
2. Entities: AmazonSystem, Product, Warehouse, StockEntry, Customer, ShoppingCart, CartItem, Order, OrderItem
3. Search: filter-chain on catalog (name, category, price range, rating)
4. Cart: add/remove/aggregate, validate stock across warehouses
5. Place order: cart → find nearest warehouse → CAS reserve each item → payment → confirm → clear cart
6. Rollback: if any reservation fails → release all. If payment fails → release all.
7. OrderItem.priceAtPurchase — price locked at order time
8. State machine: PLACED → CONFIRMED → SHIPPED → DELIVERED (synchronized transition)
9. Cancel: release stock back to warehouse
10. Observer: notify customer on every state change
11. "This combines Inventory (stock), Shopping Cart (cart), Library (search), Food Delivery (order lifecycle)"
```

---

## PlantUML Class Diagram

```plantuml
@startuml
skinparam classAttributeIconSize 0

class AmazonSystem {
    - catalog : ConcurrentHashMap
    - customers : ConcurrentHashMap
    - warehouses : ConcurrentHashMap
    - activeOrders : ConcurrentHashMap
    + addProduct(Product)
    + addStock(warehouseId, productId, qty)
    + search(SearchCriteria) : List<Product>
    + addToCart(customerId, productId, qty)
    + placeOrder(customerId, paymentMode) : Order
    + shipOrder(orderId)
    + deliverOrder(orderId)
    + cancelOrder(orderId)
}

class Product {
    - sku : String
    - name : String
    - price : double
    - category : String
    - rating : double
}

class Customer {
    - id : String
    - name : String
    - location : Location
    - cart : ShoppingCart
}

class ShoppingCart {
    - items : ConcurrentHashMap
    + addItem(Product, qty)
    + removeItem(productId)
    + getTotal() : double
    + clear()
}

class CartItem {
    - product : Product
    - quantity : int
}

class Warehouse {
    - id : String
    - name : String
    - location : Location
    - stock : ConcurrentHashMap
    + reserveStock(productId, qty) : boolean
    + releaseStock(productId, qty)
}

class StockEntry {
    - quantity : AtomicInteger
    + reserveStock(qty) : boolean
    + releaseStock(qty)
}

class Order {
    - id : String
    - customer : Customer
    - items : List<OrderItem>
    - warehouse : Warehouse
    - status : volatile OrderStatus
    - total : double
    + transition(expected, next)
}

class OrderItem {
    - product : Product
    - quantity : int
    - priceAtPurchase : double
}

class SearchCriteria {
    - name : String
    - category : String
    - minPrice : Double
    - maxPrice : Double
    - minRating : Double
}

class ProductSearchService {
    + search(catalog, criteria) : List<Product>
}

interface PaymentModeStrategy {
    + pay(amount) : PaymentResult
}

interface OrderObserver {
    + onEvent(OrderNotification)
}

enum OrderStatus {
    PLACED
    CONFIRMED
    SHIPPED
    DELIVERED
    CANCELLED
}

AmazonSystem --> Product : catalogs
AmazonSystem --> Customer : manages
AmazonSystem --> Warehouse : manages
AmazonSystem --> Order : tracks
AmazonSystem --> OrderObserver : notifies
AmazonSystem --> ProductSearchService : uses
Customer --> ShoppingCart : has
ShoppingCart --> CartItem : contains
Warehouse --> StockEntry : contains
Order --> OrderItem : contains
Order --> Customer : for
Order --> Warehouse : fulfilled by

@enduml
```

---

## 13. Comparison — Everything Combined

| Concept | Source System | How it appears in Amazon |
|---------|-------------|--------------------------|
| Stock per warehouse + CAS | Inventory | Warehouse.reserveStock/releaseStock with AtomicInteger |
| Cart + add/remove + validate | Shopping Cart | ShoppingCart per customer |
| Search with filters | Library | ProductSearchService + SearchCriteria |
| Order state machine | Food Delivery | PLACED → CONFIRMED → SHIPPED → DELIVERED |
| Observer notifications | All | OrderObserver on state changes |
| Payment strategy | All | PaymentModeStrategy (UPI, Card) |
| Compensation rollback | Library | Multi-item stock reservation + payment failure |
| Nearest warehouse | Inventory (warehouse) | findFulfillingWarehouse by distance |
| Price locking | New | OrderItem.priceAtPurchase — snapshot at order time |

### Project Structure
```
_10_Amazon/
├── entities/
│   ├── AmazonSystem.java       (search + cart + reserve + order + cancel)
│   ├── Product.java             (sku, name, price, category, rating)
│   ├── Customer.java            (has ShoppingCart)
│   ├── ShoppingCart.java        (add/remove/aggregate/clear)
│   ├── CartItem.java            (product + quantity)
│   ├── Order.java               (synchronized transition, 5-state machine)
│   ├── OrderItem.java           (priceAtPurchase — locked)
│   ├── Warehouse.java           (stock per product)
│   ├── StockEntry.java          (AtomicInteger CAS)
│   └── Location.java
├── search/
│   ├── SearchCriteria.java      (name, category, price range, rating)
│   └── ProductSearchService.java (filter-chain)
├── observer/
│   ├── OrderObserver.java
│   ├── OrderNotification.java
│   └── SMSOrderObserver.java
├── payment/
│   ├── PaymentModeStrategy.java
│   ├── PaymentResult.java
│   ├── UPIPayment.java
│   └── CardPayment.java
├── enums/
│   └── OrderStatus.java
├── Main.java
└── Amazon_Design.md
```
