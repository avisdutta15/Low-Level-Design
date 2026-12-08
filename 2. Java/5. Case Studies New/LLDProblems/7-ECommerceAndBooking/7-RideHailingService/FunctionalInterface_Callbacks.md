# How to Pass Functional Interfaces to Functions

A functional interface is an interface with exactly one abstract method. Java lets you pass it as a lambda — which makes it a callback.

---

## Built-in Functional Interfaces

| Interface | Signature | Use Case |
|---|---|---|
| `Runnable` | `() → void` | Fire-and-forget callback |
| `Consumer<T>` | `(T) → void` | Callback that receives data |
| `Function<T, R>` | `(T) → R` | Callback that transforms data |
| `Supplier<T>` | `() → T` | Callback that produces data |
| `Predicate<T>` | `(T) → boolean` | Callback that tests a condition |
| `BiConsumer<T, U>` | `(T, U) → void` | Callback with two inputs |

---

## Step-by-Step Walkthrough: `Consumer<T>`

### Step 1: What is Consumer?

It's just an interface with one method:

```java
// This is what Java provides built-in
public interface Consumer<T> {
    void accept(T t);
}
```

That's it. It takes something in, returns nothing. Like `Action<T>` in C#.

---

### Step 2: Old way — implement as a class

```java
// Before Java 8, you'd write a class
public class OrderPrinter implements Consumer<Order> {
    @Override
    public void accept(Order order) {
        System.out.println("Order: " + order.getId());
    }
}

// Usage
Consumer<Order> printer = new OrderPrinter();
printer.accept(myOrder);  // prints "Order: 123"
```

---

### Step 3: Anonymous class (shorter, still verbose)

```java
Consumer<Order> printer = new Consumer<Order>() {
    @Override
    public void accept(Order order) {
        System.out.println("Order: " + order.getId());
    }
};

printer.accept(myOrder);
```

---

### Step 4: Lambda (the shortcut)

Since `Consumer` has exactly one method (`accept`), Java says "I know which method you mean, just give me the body":

```java
Consumer<Order> printer = (order) -> {
    System.out.println("Order: " + order.getId());
};

printer.accept(myOrder);
```

Even shorter for single-line:

```java
Consumer<Order> printer = order -> System.out.println("Order: " + order.getId());

printer.accept(myOrder);
```

---

### Step 5: Pass it as a method parameter (the callback)

This is where it gets useful:

```java
// Method that accepts a callback
public void processOrder(Order order, Consumer<Order> onDone) {
    // do some work...
    order.setStatus(OrderStatus.COMPLETED);

    // call the callback — "hey, I'm done, here's the order"
    onDone.accept(order);
}
```

---

### Step 6: Call the method with a lambda

```java
// The lambda IS the callback
processOrder(myOrder, order -> System.out.println("Finished: " + order.getId()));
```

---

### What actually happens at runtime

```
processOrder(myOrder, order -> System.out.println(...))
     │                    │
     │                    └── this lambda becomes the "accept" method
     │
     ▼
public void processOrder(Order order, Consumer<Order> onDone) {
    order.setStatus(COMPLETED);
    onDone.accept(order);    ← calls your lambda here
    //            ^^^^^
    //      this is myOrder, passed to your lambda as "order"
}
```

---

### The full evolution in one view

```java
// 1. Full class
class MyCallback implements Consumer<Order> {
    public void accept(Order o) { System.out.println(o.getId()); }
}
processOrder(myOrder, new MyCallback());

// 2. Anonymous class
processOrder(myOrder, new Consumer<Order>() {
    public void accept(Order o) { System.out.println(o.getId()); }
});

// 3. Lambda (same thing, less typing)
processOrder(myOrder, o -> System.out.println(o.getId()));
```

All three do the exact same thing. The lambda is just syntax sugar for "create an object that implements this one-method interface."

---

## C# Comparison

```csharp
// C# — Action<T> is the same concept
void ProcessOrder(Order order, Action<Order> onDone) {
    order.Status = Completed;
    onDone(order);  // call the callback
}

ProcessOrder(myOrder, o => Console.WriteLine(o.Id));
```

```java
// Java — Consumer<T>
void processOrder(Order order, Consumer<Order> onDone) {
    order.setStatus(COMPLETED);
    onDone.accept(order);  // call the callback
}

processOrder(myOrder, o -> System.out.println(o.getId()));
```

Same pattern. C# uses `Action<T>` / `Func<T,R>` with `callback(arg)`. Java uses `Consumer<T>` / `Function<T,R>` with `callback.accept(arg)`.

---

## Other Functional Interfaces — Quick Examples

### Predicate (filter callback)

```java
public List<Order> findOrders(Predicate<Order> filter) {
    return orders.stream().filter(filter).collect(Collectors.toList());
}

// Usage
List<Order> pending = findOrders(o -> o.getStatus() == OrderStatus.PENDING);
List<Order> large = findOrders(o -> o.getTotal() > 500);
```

### Function (transform callback)

```java
public <R> R transformOrder(Order order, Function<Order, R> mapper) {
    return mapper.apply(order);
}

// Usage
String summary = transformOrder(order, o -> o.getId() + ": " + o.getTotal());
```

### Supplier (factory callback)

```java
public Order getOrCreate(String id, Supplier<Order> factory) {
    Order existing = orders.get(id);
    if (existing != null) return existing;
    return factory.get();  // only creates if needed (lazy)
}

// Usage
Order order = getOrCreate("O-123", () -> new Order("O-123", customer));
```

### Custom Functional Interface

```java
@FunctionalInterface
public interface RideCallback {
    void onStatusChange(Ride ride, RideStatus newStatus);
}

// Method accepts it
public void startRide(Ride ride, RideCallback callback) {
    ride.setStatus(RideStatus.IN_PROGRESS);
    callback.onStatusChange(ride, RideStatus.IN_PROGRESS);
}

// Usage
startRide(ride, (r, status) -> System.out.println(r.getId() + " is now " + status));
```

---

## When to Use What

| Scenario | Use |
|---|---|
| "Do something when X happens" | `Consumer<T>` or custom `@FunctionalInterface` |
| "Tell me yes/no about X" | `Predicate<T>` |
| "Transform X into Y" | `Function<T, R>` |
| "Give me something" | `Supplier<T>` |
| "Just run this" | `Runnable` |
| Need more than 2 params | Define your own `@FunctionalInterface` |
