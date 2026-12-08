package com.lld.onlinefooddeliveryservice.entities;

import com.lld.onlinefooddeliveryservice.enums.OrderStatus;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class Order {
    private final String id;
    private final Customer customer;
    private final Restaurant restaurant;
    private final List<OrderItem> items;
    private DeliveryPartner partner;
    private volatile OrderStatus status;
    private final double itemTotal;
    private final double deliveryFee;
    private final double totalFare;
    private final LocalDateTime placedAt;
    private LocalDateTime preparedAt;
    private LocalDateTime deliveredAt;
    private int restaurantRating;
    private int partnerRating;

    public Order(Customer customer, Restaurant restaurant, List<OrderItem> items, double deliveryFee) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.customer = customer;
        this.restaurant = restaurant;
        this.items = Collections.unmodifiableList(items);
        this.itemTotal = items.stream().mapToDouble(OrderItem::getSubtotal).sum();
        this.deliveryFee = deliveryFee;
        this.totalFare = itemTotal + deliveryFee;
        this.status = OrderStatus.PLACED;
        this.placedAt = LocalDateTime.now();
    }

    // Option 1: synchronized -- simple, correct
    public void transition(OrderStatus expected, OrderStatus next) {
        synchronized (this) {
            if (this.status != expected)
                throw new RuntimeException("Invalid transition: " + status + " > " + next);
            this.status = next;
        }
    }

    // Option 2: CAS with AtomicReference -- lock-free, fails fast
    // private final AtomicReference<OrderStatus> statusRef = new AtomicReference<>(OrderStatus.PLACED);
    //
    // public boolean transition(OrderStatus expected, OrderStatus next) {
    //     return statusRef.compareAndSet(expected, next);
    //     // Caller checks: if (!order.transition(PLACED, ACCEPTED)) > "already transitioned"
    // }
    //
    // public OrderStatus getStatus() { return statusRef.get(); }

    public String getId() { return id; }
    public Customer getCustomer() { return customer; }
    public Restaurant getRestaurant() { return restaurant; }
    public List<OrderItem> getItems() { return items; }
    public DeliveryPartner getPartner() { return partner; }
    public void setPartner(DeliveryPartner partner) { this.partner = partner; }
    public OrderStatus getStatus() { return status; }
    public double getItemTotal() { return itemTotal; }
    public double getDeliveryFee() { return deliveryFee; }
    public double getTotalFare() { return totalFare; }
    public LocalDateTime getPlacedAt() { return placedAt; }
    public LocalDateTime getPreparedAt() { return preparedAt; }
    public void setPreparedAt(LocalDateTime t) { this.preparedAt = t; }
    public LocalDateTime getDeliveredAt() { return deliveredAt; }
    public void setDeliveredAt(LocalDateTime t) { this.deliveredAt = t; }
    public int getRestaurantRating() { return restaurantRating; }
    public void setRestaurantRating(int r) { this.restaurantRating = r; }
    public int getPartnerRating() { return partnerRating; }
    public void setPartnerRating(int r) { this.partnerRating = r; }
}
