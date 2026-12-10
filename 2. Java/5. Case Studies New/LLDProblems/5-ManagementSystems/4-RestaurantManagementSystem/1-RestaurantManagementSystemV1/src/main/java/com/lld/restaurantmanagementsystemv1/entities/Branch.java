package com.lld.restaurantmanagementsystemv1.entities;

import com.lld.restaurantmanagementsystemv1.enums.OrderStatus;
import com.lld.restaurantmanagementsystemv1.enums.ReservationStatus;
import com.lld.restaurantmanagementsystemv1.enums.TableStatus;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

// A single branch of a restaurant. Owns menu, tables, staff, reservations, and orders.
//
// V1: Branch orchestrates the full flow synchronously:
//   reserve/seat -> create order -> chef prepares (blocking) -> waiter serves -> pay -> free table.
//   No kitchen queue, no observer, no async. Simple and correct.
//
// V2 adds:
//   - BlockingQueue kitchen queue with FixedThreadPool of chefs
//   - Waiter as RestaurantObserver with SingleThreadExecutor (async FIFO serve)
//   - Per-OrderItem state machine (ORDERED -> PREPARING -> READY -> SERVED)
//   - Decorator billing (BaseBill + Tax + ServiceCharge)
//   - PaymentModeStrategy (Card, Cash)
//   - Observer notifications bridge kitchen -> waiter asynchronously
public class Branch {
    private final String id;
    private final String address;
    private final Menu menu = new Menu();
    private final Map<String, Table> tables = new LinkedHashMap<>();
    private final Map<String, Reservation> reservations = new LinkedHashMap<>();
    private final Map<String, Order> activeOrders = new LinkedHashMap<>();
    private final List<Chef> chefs = new ArrayList<>();
    private final List<Waiter> waiters = new ArrayList<>();

    public Branch(String id, String address) {
        this.id = id;
        this.address = address;
    }

    // -- Setup --

    public void addTable(Table table) { tables.put(table.getId(), table); }
    public void addChef(Chef chef) { chefs.add(chef); }
    public void addWaiter(Waiter waiter) { waiters.add(waiter); }
    public Menu getMenu() { return menu; }

    // -- Table Management --

    // Find tables that are AVAILABLE and fit the party size.
    public List<Table> getAvailableTables(int partySize) {
        return tables.values().stream()
                .filter(t -> t.getStatus() == TableStatus.AVAILABLE && t.getCapacity() >= partySize)
                .collect(Collectors.toList());
    }

    // Reserve a table for a customer at a specific time.
    // synchronized to prevent two threads reserving the same table.
    public synchronized Reservation reserveTable(Customer customer, String tableId, LocalDateTime dateTime) {
        Table table = tables.get(tableId);
        if (table == null) throw new RuntimeException("Table not found: " + tableId);
        if (table.getStatus() != TableStatus.AVAILABLE) {
            throw new RuntimeException("Table " + tableId + " is not available");
        }
        table.setStatus(TableStatus.RESERVED);
        Reservation res = new Reservation(customer, table, dateTime);
        reservations.put(res.getId(), res);
        System.out.printf("    Reserved %s for %s at %s%n", tableId, customer.getName(), dateTime);
        return res;
    }

    // Cancel a reservation. Frees the table if no other reservation.
    public void cancelReservation(String reservationId) {
        Reservation res = reservations.remove(reservationId);
        if (res == null) throw new RuntimeException("Reservation not found: " + reservationId);
        res.setStatus(ReservationStatus.CANCELLED);
        res.getTable().setStatus(TableStatus.AVAILABLE);
        System.out.printf("    Cancelled reservation %s%n", reservationId);
    }

    // Seat a reservation. Table goes from RESERVED to OCCUPIED, waiter assigned.
    public void seatReservation(String reservationId, Waiter waiter) {
        Reservation res = reservations.get(reservationId);
        if (res == null) throw new RuntimeException("Reservation not found");
        Table table = res.getTable();
        table.setStatus(TableStatus.OCCUPIED);
        table.setAssignedWaiter(waiter);
        System.out.printf("    Seated %s at %s | Waiter: %s%n",
                res.getCustomer().getName(), table.getId(), waiter.getName());
    }

    // Walk-in seating. Table goes directly to OCCUPIED, waiter assigned.
    public void seatWalkIn(String tableId, Waiter waiter) {
        Table table = tables.get(tableId);
        if (table == null) throw new RuntimeException("Table not found: " + tableId);
        if (table.getStatus() != TableStatus.AVAILABLE) {
            throw new RuntimeException("Table " + tableId + " is not available for walk-in");
        }
        table.setStatus(TableStatus.OCCUPIED);
        table.setAssignedWaiter(waiter);
        System.out.printf("    Walk-in seated at %s | Waiter: %s%n", tableId, waiter.getName());
    }

    // -- Order Management --

    // Create an order for an occupied table.
    public Order createOrder(String tableId) {
        Table table = tables.get(tableId);
        if (table == null) throw new RuntimeException("Table not found: " + tableId);
        if (table.getStatus() != TableStatus.OCCUPIED) {
            throw new RuntimeException("Table " + tableId + " is not occupied");
        }
        Order order = new Order(table);
        activeOrders.put(order.getId(), order);
        return order;
    }

    // V1: synchronous kitchen. Chef prepares the whole order, blocks until done.
    // V2: submitToKitchen() puts OrderItems onto a BlockingQueue. Chefs pull and prepare async.
    public void prepareOrder(String orderId) {
        Order order = activeOrders.get(orderId);
        if (order == null) throw new RuntimeException("Order not found");
        order.transition(OrderStatus.PLACED, OrderStatus.IN_PROGRESS);

        // Pick a chef (round-robin would be better, but simplest: first available)
        Chef chef = chefs.get(0);
        chef.prepareOrder(order);

        order.transition(OrderStatus.IN_PROGRESS, OrderStatus.READY);
    }

    // V1: synchronous serve. Waiter assigned to the table serves the order.
    // V2: Waiter auto-serves via Observer notification + SingleThreadExecutor.
    public void serveOrder(String orderId) {
        Order order = activeOrders.get(orderId);
        if (order == null) throw new RuntimeException("Order not found");
        order.transition(OrderStatus.READY, OrderStatus.SERVED);

        Waiter waiter = order.getTable().getAssignedWaiter();
        if (waiter != null) {
            waiter.serveOrder(order);
        }
    }

    // V1: simple total. No tax, no service charge decorator.
    // V2: BaseBill + TaxDecorator(5%) + ServiceChargeDecorator(Rs 50) -- stacked decorators.
    public double generateBill(String orderId) {
        Order order = activeOrders.get(orderId);
        if (order == null) throw new RuntimeException("Order not found");
        if (order.getStatus() != OrderStatus.SERVED) {
            throw new RuntimeException("Order not fully served yet");
        }
        double total = order.getTotal();
        System.out.printf("    Bill for order %s: Rs %.0f%n", orderId.substring(0, 8), total);
        return total;
    }

    // V1: simple pay. No PaymentModeStrategy.
    // V2: PaymentModeStrategy.pay(bill.calculateTotal()) with Card/Cash strategies.
    public void pay(String orderId) {
        Order order = activeOrders.get(orderId);
        if (order == null) throw new RuntimeException("Order not found");
        order.transition(OrderStatus.SERVED, OrderStatus.PAID);

        // Free the table
        Table table = order.getTable();
        table.setStatus(TableStatus.AVAILABLE);
        table.setAssignedWaiter(null);
        activeOrders.remove(orderId);

        System.out.printf("    Payment received for order %s. Table %s is now available.%n",
                orderId.substring(0, 8), table.getId());
    }

    // -- Accessors --

    public String getId() { return id; }
    public String getAddress() { return address; }
    public Map<String, Table> getTables() { return Collections.unmodifiableMap(tables); }
}
