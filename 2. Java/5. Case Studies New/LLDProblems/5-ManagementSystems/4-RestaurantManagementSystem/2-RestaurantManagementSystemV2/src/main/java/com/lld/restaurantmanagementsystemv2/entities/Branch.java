package com.lld.restaurantmanagementsystemv2.entities;

import com.lld.restaurantmanagementsystemv2.billing.*;
import com.lld.restaurantmanagementsystemv2.enums.*;
import com.lld.restaurantmanagementsystemv2.observer.*;
import com.lld.restaurantmanagementsystemv2.payment.*;
import com.lld.restaurantmanagementsystemv2.staff.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.*;
import java.util.stream.Collectors;

public class Branch {
    private final String id;
    private final String address;
    private final Menu menu = new Menu();
    private final ConcurrentHashMap<String, Table> tables = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Reservation> reservations = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Order> activeOrders = new ConcurrentHashMap<>();
    private final CopyOnWriteArrayList<RestaurantObserver> observers = new CopyOnWriteArrayList<>();

    // Kitchen -- queue + chef thread pool owned by Branch
    private final BlockingQueue<OrderItem> kitchenQueue = new LinkedBlockingQueue<>();
    private final ExecutorService kitchen;
    private volatile boolean running = true;

    public Branch(String id, String address, List<Chef> chefs) {
        this.id = id;
        this.address = address;
        this.kitchen = Executors.newFixedThreadPool(chefs.size());
        for (Chef chef : chefs) {
            kitchen.submit(() -> cookLoop(chef));
        }
    }

    //  Kitchen cook loop 
    private void cookLoop(Chef chef) {
        while (running) {
            try {
                OrderItem item = kitchenQueue.take();
                chef.prepareItem(item);
                notifyObservers(new RestaurantEventData(
                        RestaurantEvent.ORDER_READY,
                        item.getMenuItem().getName() + " ready", item));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    //  Observer 
    public void subscribe(RestaurantObserver o) { observers.add(o); }
    public void unsubscribe(RestaurantObserver o) { observers.remove(o); }

    private void notifyObservers(RestaurantEventData data) {
        for (RestaurantObserver o : observers) o.onEvent(data);
    }

    //  Setup 
    public void addTable(Table table) { tables.put(table.getId(), table); }
    public Menu getMenu() { return menu; }

    //  Available tables 
    public List<Table> getAvailableTables(int partySize) {
        return tables.values().stream()
                .filter(t -> t.getStatus() == TableStatus.AVAILABLE && t.getCapacity() >= partySize)
                .collect(Collectors.toList());
    }

    //  Reservation 
    public synchronized Reservation reserveTable(Customer customer, String tableId, LocalDateTime dateTime) {
        Table table = tables.get(tableId);
        if (table == null) throw new RuntimeException("Table not found: " + tableId);
        if (table.getStatus() != TableStatus.AVAILABLE)
            throw new RuntimeException("Table not available: " + tableId);
        table.setStatus(TableStatus.RESERVED);
        Reservation res = new Reservation(customer, table, dateTime);
        reservations.put(res.getId(), res);
        System.out.println("Reserved " + tableId + " for " + customer.getName());
        return res;
    }

    public void cancelReservation(String resId) {
        Reservation res = reservations.remove(resId);
        if (res == null) throw new RuntimeException("Reservation not found");
        res.setStatus(ReservationStatus.CANCELLED);
        res.getTable().setStatus(TableStatus.AVAILABLE);
        System.out.println("Cancelled reservation " + resId);
    }

    public void seatReservation(String resId, Waiter waiter) {
        Reservation res = reservations.get(resId);
        if (res == null) throw new RuntimeException("Reservation not found");
        res.getTable().setStatus(TableStatus.OCCUPIED);
        res.getTable().assignWaiter(waiter);
        System.out.println("Seated reservation at " + res.getTable().getId() + " | Waiter: " + waiter.getName());
    }

    //  Walk-in 
    public Table seatWalkIn(String tableId, Waiter waiter) {
        Table table = tables.get(tableId);
        if (table == null || table.getStatus() != TableStatus.AVAILABLE)
            throw new RuntimeException("Table not available: " + tableId);
        table.setStatus(TableStatus.OCCUPIED);
        table.assignWaiter(waiter);
        System.out.println("Walk-in seated at " + tableId + " | Waiter: " + waiter.getName());
        return table;
    }

    //  Order 
    public Order createOrder(String tableId) {
        Table table = tables.get(tableId);
        if (table == null || table.getStatus() != TableStatus.OCCUPIED)
            throw new RuntimeException("Table not occupied: " + tableId);
        Order order = new Order(table);
        activeOrders.put(order.getId(), order);
        System.out.println("Order " + order.getId() + " created for " + tableId);
        return order;
    }

    public void submitToKitchen(String orderId) {
        Order order = activeOrders.get(orderId);
        if (order == null) throw new RuntimeException("Order not found");
        if (order.getItems().isEmpty()) throw new RuntimeException("Empty order");
        for (OrderItem item : order.getItems()) {
            kitchenQueue.offer(item);
        }
        System.out.println("[Kitchen] Order " + orderId + " submitted (" + order.getItems().size() + " items)");
    }

    //  Bill 
    public BillComponent generateBill(String orderId, double taxRate, double serviceCharge) {
        Order order = activeOrders.get(orderId);
        if (order == null) throw new RuntimeException("Order not found");
        if (!order.isFullyServed()) throw new RuntimeException("Not all items served");
        BillComponent bill = new BaseBill(order);
        bill = new TaxDecorator(bill, taxRate);
        bill = new ServiceChargeDecorator(bill, serviceCharge);
        return bill;
    }

    //  Payment 
    public PaymentResult processPayment(String orderId, PaymentModeStrategy payment, BillComponent bill) {
        Order order = activeOrders.get(orderId);
        if (order == null) throw new RuntimeException("Order not found");
        PaymentResult result = payment.pay(bill.calculateTotal());
        if (result.isSuccess()) {
            order.getTable().setStatus(TableStatus.AVAILABLE);
            order.getTable().assignWaiter(null);
            activeOrders.remove(orderId);
            notifyObservers(new RestaurantEventData(RestaurantEvent.PAYMENT_COMPLETED,
                    "Table " + order.getTable().getId() + " paid ₹" + String.format("%.2f", bill.calculateTotal())));
        }
        return result;
    }

    public void shutdown() {
        running = false;
        kitchen.shutdownNow();
    }

    public String getId() { return id; }
    public String getAddress() { return address; }
}
