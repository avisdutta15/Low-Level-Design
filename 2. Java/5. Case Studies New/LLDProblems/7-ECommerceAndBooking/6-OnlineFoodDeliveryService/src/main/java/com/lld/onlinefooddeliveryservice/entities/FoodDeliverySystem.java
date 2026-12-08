package com.lld.onlinefooddeliveryservice.entities;

import com.lld.onlinefooddeliveryservice.enums.*;
import com.lld.onlinefooddeliveryservice.matching.MatchingStrategy;
import com.lld.onlinefooddeliveryservice.observer.*;
import com.lld.onlinefooddeliveryservice.payment.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;

public class FoodDeliverySystem {
    private final ConcurrentHashMap<String, Customer> customers = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Restaurant> restaurants = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, DeliveryPartner> partners = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Order> activeOrders = new ConcurrentHashMap<>();
    private final CopyOnWriteArrayList<Order> orderHistory = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<DeliveryObserver> observers = new CopyOnWriteArrayList<>();
    private final MatchingStrategy matchingStrategy;
    private static final double DELIVERY_RATE_PER_KM = 5.0;

    public FoodDeliverySystem(MatchingStrategy matchingStrategy) {
        this.matchingStrategy = matchingStrategy;
    }

    //  Setup 
    public void addCustomer(Customer c) { customers.put(c.getId(), c); }
    public void addRestaurant(Restaurant r) { restaurants.put(r.getId(), r); }
    public void addPartner(DeliveryPartner p) { partners.put(p.getId(), p); }
    public void subscribe(DeliveryObserver o) { observers.add(o); }

    private void notify(DeliveryEvent event, String orderId, String message) {
        DeliveryNotification n = new DeliveryNotification(event, orderId, message);
        for (DeliveryObserver o : observers) o.onEvent(n);
    }

    //  Phase 1: Customer places order 
    public Order placeOrder(String customerId, String restaurantId, List<OrderItem> items) {
        Customer customer = customers.get(customerId);
        if (customer == null) throw new RuntimeException("Customer not found");
        Restaurant restaurant = restaurants.get(restaurantId);
        if (restaurant == null) throw new RuntimeException("Restaurant not found");
        if (restaurant.getStatus() != RestaurantStatus.OPEN)
            throw new RuntimeException("Restaurant is closed");
        if (items.isEmpty()) throw new RuntimeException("Order cannot be empty");

        double deliveryFee = restaurant.getLocation().distanceTo(customer.getLocation()) * DELIVERY_RATE_PER_KM;
        Order order = new Order(customer, restaurant, items, deliveryFee);
        activeOrders.put(order.getId(), order);

        notify(DeliveryEvent.ORDER_PLACED, order.getId(),
                customer.getName() + " ordered from " + restaurant.getName() +
                " | Items: ₹" + String.format("%.2f", order.getItemTotal()) +
                " | Delivery: ₹" + String.format("%.2f", deliveryFee) +
                " | Total: ₹" + String.format("%.2f", order.getTotalFare()));
        return order;
    }

    //  Restaurant accepts/rejects 
    public void acceptOrder(String orderId) {
        Order order = getOrder(orderId);
        order.transition(OrderStatus.PLACED, OrderStatus.ACCEPTED);
        notify(DeliveryEvent.ORDER_ACCEPTED, orderId,
                order.getRestaurant().getName() + " accepted the order");
    }

    public void rejectOrder(String orderId) {
        Order order = getOrder(orderId);
        order.transition(OrderStatus.PLACED, OrderStatus.CANCELLED);
        activeOrders.remove(orderId);
        notify(DeliveryEvent.ORDER_CANCELLED, orderId,
                order.getRestaurant().getName() + " rejected the order");
    }

    //  Phase 2: Restaurant prepares 
    public void startPreparing(String orderId) {
        Order order = getOrder(orderId);
        order.transition(OrderStatus.ACCEPTED, OrderStatus.PREPARING);
        notify(DeliveryEvent.ORDER_PREPARING, orderId, "Restaurant is preparing your food");
    }

    public void markReady(String orderId) {
        Order order = getOrder(orderId);
        order.transition(OrderStatus.PREPARING, OrderStatus.READY_FOR_PICKUP);
        order.setPreparedAt(LocalDateTime.now());
        notify(DeliveryEvent.ORDER_READY, orderId, "Food is ready for pickup");
        assignPartner(orderId);
    }

    //  Partner assignment (auto on markReady) 
    private void assignPartner(String orderId) {
        Order order = getOrder(orderId);
        DeliveryPartner matched = matchingStrategy.findPartner(
                new ArrayList<>(partners.values()), order.getRestaurant().getLocation());

        if (matched == null) {
            notify(DeliveryEvent.ORDER_CANCELLED, orderId, "No delivery partners available");
            order.transition(OrderStatus.READY_FOR_PICKUP, OrderStatus.CANCELLED);
            return;
        }

        if (!matched.tryAssign()) {
            notify(DeliveryEvent.ORDER_CANCELLED, orderId, "Partner became unavailable");
            order.transition(OrderStatus.READY_FOR_PICKUP, OrderStatus.CANCELLED);
            return;
        }

        order.setPartner(matched);
        order.transition(OrderStatus.READY_FOR_PICKUP, OrderStatus.PARTNER_ASSIGNED);
        notify(DeliveryEvent.PARTNER_ASSIGNED, orderId,
                "Partner " + matched.getName() + " assigned, heading to restaurant");
    }

    //  Phase 3: Delivery 
    public void pickUpOrder(String orderId) {
        Order order = getOrder(orderId);
        order.transition(OrderStatus.PARTNER_ASSIGNED, OrderStatus.PICKED_UP);
        notify(DeliveryEvent.ORDER_PICKED_UP, orderId,
                order.getPartner().getName() + " picked up your food");
    }

    public void markEnRoute(String orderId) {
        Order order = getOrder(orderId);
        order.transition(OrderStatus.PICKED_UP, OrderStatus.EN_ROUTE);
        notify(DeliveryEvent.ORDER_EN_ROUTE, orderId, "Your food is on the way!");
    }

    public void deliverOrder(String orderId) {
        Order order = getOrder(orderId);
        order.transition(OrderStatus.EN_ROUTE, OrderStatus.DELIVERED);
        order.setDeliveredAt(LocalDateTime.now());
        notify(DeliveryEvent.ORDER_DELIVERED, orderId,
                "Delivered to " + order.getCustomer().getName() +
                " | Total: ₹" + String.format("%.2f", order.getTotalFare()));
    }

    //  Payment 
    public PaymentResult processPayment(String orderId, PaymentModeStrategy paymentMode) {
        Order order = getOrder(orderId);
        if (order.getStatus() != OrderStatus.DELIVERED) throw new RuntimeException("Order not delivered");
        PaymentResult result = paymentMode.pay(order.getTotalFare());
        if (result.isSuccess()) {
            order.transition(OrderStatus.DELIVERED, OrderStatus.PAID);
            order.getPartner().release();
            activeOrders.remove(orderId);
            orderHistory.add(order);
            notify(DeliveryEvent.ORDER_PAID, orderId, "Payment: " + result.getMessage());
        }
        return result;
    }

    //  Cancel 
    public void cancelOrder(String orderId) {
        Order order = getOrder(orderId);
        OrderStatus status = order.getStatus();
        if (status == OrderStatus.PICKED_UP || status == OrderStatus.EN_ROUTE ||
            status == OrderStatus.DELIVERED || status == OrderStatus.PAID)
            throw new RuntimeException("Cannot cancel in status: " + status);
        order.transition(status, OrderStatus.CANCELLED);
        if (order.getPartner() != null) order.getPartner().release();
        activeOrders.remove(orderId);
        notify(DeliveryEvent.ORDER_CANCELLED, orderId, "Order cancelled");
    }

    //  Rating (one-way: customer rates restaurant + partner) 
    public void rateOrder(String orderId, int restaurantScore, int partnerScore) {
        Order order = null;
        for (Order o : orderHistory) {
            if (o.getId().equals(orderId)) { order = o; break; }
        }
        if (order == null) throw new RuntimeException("Order not found");
        if (order.getStatus() != OrderStatus.PAID) throw new RuntimeException("Can only rate after payment");

        if (restaurantScore >= 1 && restaurantScore <= 5) {
            order.setRestaurantRating(restaurantScore);
            order.getRestaurant().addRating(restaurantScore);
            System.out.println("[Rating] " + order.getCustomer().getName() + " rated " +
                    order.getRestaurant().getName() + ": " + restaurantScore + "/5");
        }
        if (partnerScore >= 1 && partnerScore <= 5 && order.getPartner() != null) {
            order.setPartnerRating(partnerScore);
            order.getPartner().addRating(partnerScore);
            System.out.println("[Rating] " + order.getCustomer().getName() + " rated partner " +
                    order.getPartner().getName() + ": " + partnerScore + "/5");
        }
    }

    private Order getOrder(String orderId) {
        Order order = activeOrders.get(orderId);
        if (order == null) throw new RuntimeException("Order not found: " + orderId);
        return order;
    }
}
