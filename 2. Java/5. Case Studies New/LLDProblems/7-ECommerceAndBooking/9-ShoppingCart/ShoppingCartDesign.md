# Shopping Cart — LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Domain Notes](#2-domain-notes)
- [3. Requirements](#3-requirements)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Discount Strategies](#6-discount-strategies)
- [7. Coupons](#7-coupons)
- [8. Interaction Flows](#8-interaction-flows)
- [9. PlantUML Class Diagram](#9-plantuml-class-diagram)
- [10. Design Patterns](#10-design-patterns)
- [11. Concurrency](#11-concurrency)
- [12. Quick Reference — Interview Flow](#12-quick-reference--interview-flow)
- [13. Comparison with Previous Systems](#13-comparison-with-previous-systems)

---

## 1. Problem Statement

Design a shopping cart system where customers add products, quantities aggregate, stock is validated, and multiple discount strategies (percentage, fixed, buy-X-get-Y, category) are applied via coupons — with one coupon at a time, TTL, and minimum cart value enforcement.

---

## 2. Domain Notes

```
A ShoppingCart belongs to a Customer and holds CartItems.
A CartItem links a Product to a quantity.
A Product has stock tracked via AtomicInteger (CAS for thread-safe reserve/release).
Adding to cart validates stock availability — can't add more than available.
  If the same product is added again, quantities aggregate.
Removing removes the item entirely. Update replaces quantity (re-validates stock).

Discounts are applied via DiscountStrategy — pluggable:
  PercentageDiscount    — X% off subtotal
  FixedAmountDiscount   — flat ₹X off (min 0)
  BuyXGetYDiscount      — buy X, get Y free for a specific product
  CategoryDiscount      — X% off all items in a category

Coupons wrap a DiscountStrategy + metadata (code, type, expiry, min cart value).
  One coupon at a time — applying a new coupon replaces the previous one.
  Coupon types: SEASONAL, BANK, LOYALTY.
  isValid() checks expiry + minimum cart value.

Stock is NOT reserved on add-to-cart — only validated.
  Real reservation (CAS) happens at checkout (not in this system — Amazon system does that).
```

---

## 3. Requirements

### Functional
1. Add products with quantity, aggregate if same product added again
2. Remove items completely, update quantity
3. Validate stock on add and update
4. Apply discount strategies: percentage, fixed, buy-X-get-Y, category
5. Coupons: seasonal, bank, loyalty — one at a time, replaces previous
6. Coupon validation: expiry + minimum cart value
7. Calculate subtotal and total (after coupon)

### Non-Functional
1. Stock validation is a snapshot, not a reservation
2. CAS on Product.stock for thread-safe operations
3. ConcurrentHashMap for cart items
4. Extensible: new discount strategies without modifying existing code

---

## 4. Core Entities (Top-Down)

```
ShoppingCart (per customer)
  ├── Customer (id, name, email)
  ├── Map<String, CartItem> items (productId → CartItem)
  ├── Coupon appliedCoupon (nullable, one at a time)
  │
  ├── CartItem (product, quantity)
  ├── Product (id, name, price, category, AtomicInteger stock)
  │
  ├── DiscountStrategy → concrete strategies
  └── Coupon → wraps DiscountStrategy + metadata
```

---

## 5. Entity Details

### Product

| Field/Method | Description |
|---|---|
| `String id, name, category` | Identity |
| `double price` | Unit price |
| `AtomicInteger stock` | CAS-safe stock |
| `isAvailable(qty) → boolean` | stock.get() >= qty |
| `reserveStock(qty) → boolean` | CAS loop (for checkout) |
| `releaseStock(qty)` | addAndGet (for cancel) |

### ShoppingCart

| Field/Method | Description |
|---|---|
| `Map<String, CartItem> items` | ConcurrentHashMap |
| `Coupon appliedCoupon` | One at a time, nullable |
| `addItem(Product, qty)` | Validate stock → aggregate or create |
| `removeItem(productId)` | Remove entirely |
| `updateQuantity(productId, qty)` | Replace qty, validate stock, remove if ≤ 0 |
| `applyCoupon(Coupon) → boolean` | Validate → replace existing |
| `removeCoupon()` | Clear coupon |
| `getSubtotal() → double` | Sum of item subtotals |
| `getTotal() → double` | Subtotal → apply coupon → result |

### Coupon

| Field/Method | Description |
|---|---|
| `String code` | "SUMMER10", "HDFC5000" |
| `CouponType type` | SEASONAL, BANK, LOYALTY |
| `DiscountStrategy strategy` | The actual discount logic |
| `LocalDateTime expiry` | When it expires |
| `double minCartValue` | Minimum subtotal to apply |
| `isValid(subtotal) → boolean` | Checks expiry + min value |
| `apply(subtotal, items) → double` | Delegates to strategy |

---

## 6. Discount Strategies

```
DiscountStrategy (interface)
├── double applyDiscount(double subtotal, List<CartItem> items)
│
├── PercentageDiscount(10)       — subtotal × 0.9
├── FixedAmountDiscount(5000)    — subtotal - 5000 (min 0)
├── BuyXGetYDiscount("P2", 2, 1) — buy 2 get 1 free on product P2
├── CategoryDiscount("Electronics", 20) — 20% off all Electronics items
```

Each strategy takes full context (subtotal + items) so it can compute cart-level or item-level discounts.

---

## 7. Coupons

```
Coupon wraps DiscountStrategy + metadata:
  SEASONAL coupon → PercentageDiscount(10%)
  BANK coupon     → FixedAmountDiscount(₹5000)
  LOYALTY coupon  → BuyXGetYDiscount("P2", 2, 1)

One coupon at a time:
  applyCoupon(new coupon) → replaces existing
  removeCoupon() → clears

Validation:
  isValid(subtotal) → now < expiry AND subtotal >= minCartValue
  Expired → rejected. Below minimum → rejected.
```

---

## 8. Interaction Flows

### Add Item
```
1. Validate product not null, qty > 0
2. If product already in cart: newQty = existing + qty
3. Validate product.isAvailable(newQty)
4. Update or create CartItem
```

### Apply Coupon
```
1. Calculate subtotal
2. coupon.isValid(subtotal) → check expiry + min value
3. If valid → set as appliedCoupon (replaces existing)
4. If invalid → return false
```

### Get Total
```
1. subtotal = sum of all item subtotals
2. If coupon valid → total = coupon.apply(subtotal, items)
3. Else → total = subtotal
4. Return max(0, total)
```

---

## 9. PlantUML Class Diagram

```plantuml
@startuml
skinparam classAttributeIconSize 0

class ShoppingCart {
    - cartId : String
    - customer : Customer
    - items : ConcurrentHashMap
    - appliedCoupon : Coupon
    + addItem(Product, qty)
    + removeItem(productId)
    + updateQuantity(productId, qty)
    + applyCoupon(Coupon) : boolean
    + removeCoupon()
    + getSubtotal() : double
    + getTotal() : double
}

class Customer {
    - id : String
    - name : String
    - email : String
}

class Product {
    - id : String
    - name : String
    - price : double
    - category : String
    - stock : AtomicInteger
    + isAvailable(qty) : boolean
    + reserveStock(qty) : boolean
    + releaseStock(qty)
}

class CartItem {
    - product : Product
    - quantity : int
    + getSubtotal() : double
}

class Coupon {
    - code : String
    - type : CouponType
    - strategy : DiscountStrategy
    - expiry : LocalDateTime
    - minCartValue : double
    + isValid(subtotal) : boolean
    + apply(subtotal, items) : double
}

interface DiscountStrategy {
    + applyDiscount(subtotal, items) : double
}
class PercentageDiscount implements DiscountStrategy
class FixedAmountDiscount implements DiscountStrategy
class BuyXGetYDiscount implements DiscountStrategy
class CategoryDiscount implements DiscountStrategy

enum CouponType {
    SEASONAL
    BANK
    LOYALTY
}

ShoppingCart --> Customer : belongs to
ShoppingCart --> CartItem : contains
ShoppingCart --> Coupon : applies (one at a time)
CartItem --> Product : references
Coupon --> DiscountStrategy : wraps

@enduml
```

---

## 10. Design Patterns

| Pattern | Where | Why |
|---------|-------|-----|
| **Strategy** | DiscountStrategy (percentage, fixed, buy-X-get-Y, category) | Pluggable discount logic |
| **Wrapper** | Coupon wraps DiscountStrategy + metadata | Adds expiry, min value, code to any strategy |
| **CAS** | Product.stock (AtomicInteger) | Thread-safe stock validation/reservation |

---

## 11. Concurrency

| Component | Mechanism | Why |
|---|---|---|
| `Product.stock` | AtomicInteger + CAS | Thread-safe reserve/release |
| `ShoppingCart.items` | ConcurrentHashMap | Per-customer, safe for concurrent API |

### Stock validation vs reservation
```
addToCart: checks isAvailable (snapshot — not reserved)
Checkout (in Amazon system): reserveStock via CAS (actually decrements)
Between addToCart and checkout, stock may change — CAS handles this at checkout.
```

---

## 12. Quick Reference — Interview Flow

```
1. "Shopping cart with products, discounts, coupons"
2. Entities: ShoppingCart, CartItem, Product, Customer, Coupon
3. Add: validate stock → aggregate if exists
4. DiscountStrategy: percentage, fixed, buy-X-get-Y, category
5. Coupon wraps strategy + metadata (code, expiry, min value)
6. One coupon at a time — replaces previous
7. Total: subtotal → apply coupon → result
8. Stock: validate on add, reserve (CAS) on checkout
```

---

## 13. Comparison with Previous Systems

| Concept | Inventory | Shopping Cart |
|---------|-----------|---------------|
| Stock tracking | Per-warehouse StockEntry | On Product (AtomicInteger) |
| Validation | Remove rejects if insufficient | Add validates availability |
| Strategy | ReplenishmentStrategy | DiscountStrategy (4 types) |
| Multi-strategy | One replenishment | Multiple discounts + coupon exclusivity |
| New concept | Ordered locking | Coupon wrapping Strategy + exclusivity + TTL |

### Project Structure
```
_4_ShoppingCart/
├── entities/
│   ├── ShoppingCart.java     (add/remove/update/coupon/total)
│   ├── CartItem.java         (product + quantity)
│   ├── Product.java          (AtomicInteger stock, CAS)
│   ├── Customer.java
│   └── Coupon.java           (wraps strategy + metadata)
├── strategies/
│   ├── DiscountStrategy.java (interface)
│   ├── PercentageDiscount.java
│   ├── FixedAmountDiscount.java
│   ├── BuyXGetYDiscount.java
│   └── CategoryDiscount.java
├── enums/
│   └── CouponType.java       (SEASONAL, BANK, LOYALTY)
├── Main.java
└── ShoppingCart_Design.md
```
