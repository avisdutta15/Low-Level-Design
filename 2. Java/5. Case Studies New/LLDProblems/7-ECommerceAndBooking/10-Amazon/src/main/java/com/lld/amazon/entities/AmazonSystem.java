package com.lld.amazon.entities;

import com.lld.amazon.enums.OrderStatus;
import com.lld.amazon.observer.*;
import com.lld.amazon.payment.*;
import com.lld.amazon.search.*;

import java.util.*;
import java.util.concurrent.*;

public class AmazonSystem {
    private final ConcurrentHashMap<String, Product> catalog = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Customer> customers = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Warehouse> warehouses = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Order> activeOrders = new ConcurrentHashMap<>();
    private final CopyOnWriteArrayList<Order> orderHistory = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<OrderObserver> observers = new CopyOnWriteArrayList<>();
    private final ProductSearchService searchService = new ProductSearchService();

    //  Setup 
    public void addProduct(Product p) { catalog.put(p.getSku(), p); }
    public void addCustomer(Customer c) { customers.put(c.getId(), c); }
    public void addWarehouse(Warehouse w) { warehouses.put(w.getId(), w); }
    public void subscribe(OrderObserver o) { observers.add(o); }

    private void notify(String orderId, String message) {
        OrderNotification n = new OrderNotification(orderId, message);
        for (OrderObserver o : observers) o.onEvent(n);
    }

    //  Add stock to warehouse 
    public void addStock(String warehouseId, String productId, int qty) {
        Warehouse w = warehouses.get(warehouseId);
        if (w == null) throw new RuntimeException("Warehouse not found: " + warehouseId);
        if (!catalog.containsKey(productId)) throw new RuntimeException("Product not found: " + productId);
        w.addStock(productId, qty);
    }

    //  Search 
    public List<Product> search(SearchCriteria criteria) {
        return searchService.search(catalog.values(), criteria);
    }

    //  Cart operations 
    public void addToCart(String customerId, String productId, int qty) {
        Customer customer = getCustomer(customerId);
        Product product = catalog.get(productId);
        if (product == null) throw new RuntimeException("Product not found: " + productId);

        // Validate total stock across all warehouses
        int totalStock = 0;
        for (Warehouse w : warehouses.values()) totalStock += w.getStock(productId);

        CartItem existing = null;
        for (CartItem item : customer.getCart().getItems()) {
            if (item.getProduct().getSku().equals(productId)) { existing = item; break; }
        }
        int requiredQty = (existing != null) ? existing.getQuantity() + qty : qty;
        if (totalStock < requiredQty)
            throw new RuntimeException("Insufficient stock for " + product.getName() +
                    ". Available: " + totalStock + ", Requested: " + requiredQty);

        customer.getCart().addItem(product, qty);
    }

    public void removeFromCart(String customerId, String productId) {
        getCustomer(customerId).getCart().removeItem(productId);
    }

    //  Place Order (cart > reserve > pay > confirm) 
    public Order placeOrder(String customerId, PaymentModeStrategy paymentMode) {
        Customer customer = getCustomer(customerId);
        ShoppingCart cart = customer.getCart();
        if (cart.isEmpty()) throw new RuntimeException("Cart is empty");

        // Find nearest warehouse that can fulfill all items
        Warehouse warehouse = findFulfillingWarehouse(cart, customer.getLocation());
        if (warehouse == null) throw new RuntimeException("No warehouse can fulfill this order");

        // Reserve stock -- with rollback on failure
        List<CartItem> reserved = new ArrayList<>();
        for (CartItem item : cart.getItems()) {
            if (warehouse.reserveStock(item.getProduct().getSku(), item.getQuantity())) {
                reserved.add(item);
            } else {
                // Rollback all previously reserved
                for (CartItem r : reserved) {
                    warehouse.releaseStock(r.getProduct().getSku(), r.getQuantity());
                }
                throw new RuntimeException("Insufficient stock for " + item.getProduct().getName() + " at " + warehouse.getName());
            }
        }

        // Create order with locked-in prices
        List<OrderItem> orderItems = new ArrayList<>();
        for (CartItem item : cart.getItems()) {
            orderItems.add(new OrderItem(item.getProduct(), item.getQuantity()));
        }
        double total = 0;
        for (OrderItem item : orderItems) total += item.getSubtotal();

        Order order = new Order(customer, orderItems, warehouse, total);

        // Process payment
        PaymentResult result = paymentMode.pay(total);
        if (!result.isSuccess()) {
            // Rollback stock
            for (CartItem item : cart.getItems()) {
                warehouse.releaseStock(item.getProduct().getSku(), item.getQuantity());
            }
            throw new RuntimeException("Payment failed: " + result.getMessage());
        }

        order.transition(OrderStatus.PLACED, OrderStatus.CONFIRMED);
        activeOrders.put(order.getId(), order);
        cart.clear();

        notify(order.getId(), "Order confirmed for " + customer.getName() +
                " | Total: ₹" + String.format("%.2f", total) + " | Warehouse: " + warehouse.getName());
        return order;
    }

    //  Ship + Deliver 
    public void shipOrder(String orderId) {
        Order order = getOrder(orderId);
        order.transition(OrderStatus.CONFIRMED, OrderStatus.SHIPPED);
        notify(orderId, "Order shipped from " + order.getWarehouse().getName());
    }

    public void deliverOrder(String orderId) {
        Order order = getOrder(orderId);
        order.transition(OrderStatus.SHIPPED, OrderStatus.DELIVERED);
        activeOrders.remove(orderId);
        orderHistory.add(order);
        notify(orderId, "Delivered to " + order.getCustomer().getName());
    }

    //  Cancel 
    public void cancelOrder(String orderId) {
        Order order = getOrder(orderId);
        OrderStatus status = order.getStatus();
        if (status == OrderStatus.SHIPPED || status == OrderStatus.DELIVERED)
            throw new RuntimeException("Cannot cancel in status: " + status);

        order.transition(status, OrderStatus.CANCELLED);

        // Release stock back to warehouse
        for (OrderItem item : order.getItems()) {
            order.getWarehouse().releaseStock(item.getProduct().getSku(), item.getQuantity());
        }
        activeOrders.remove(orderId);
        notify(orderId, "Order cancelled, stock released");
    }

    //  Find nearest warehouse that can fulfill all items 
    private Warehouse findFulfillingWarehouse(ShoppingCart cart, Location customerLocation) {
        Warehouse best = null;
        double bestDist = Double.MAX_VALUE;

        for (Warehouse w : warehouses.values()) {
            boolean canFulfill = true;
            for (CartItem item : cart.getItems()) {
                if (w.getStock(item.getProduct().getSku()) < item.getQuantity()) {
                    canFulfill = false;
                    break;
                }
            }
            if (canFulfill) {
                double dist = w.getLocation().distanceTo(customerLocation);
                if (dist < bestDist) { bestDist = dist; best = w; }
            }
        }
        return best;
    }

    private Customer getCustomer(String id) {
        Customer c = customers.get(id);
        if (c == null) throw new RuntimeException("Customer not found: " + id);
        return c;
    }

    private Order getOrder(String id) {
        Order o = activeOrders.get(id);
        if (o == null) throw new RuntimeException("Order not found: " + id);
        return o;
    }
}
