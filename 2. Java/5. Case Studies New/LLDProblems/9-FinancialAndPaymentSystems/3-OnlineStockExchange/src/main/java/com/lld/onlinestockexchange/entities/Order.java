package com.lld.onlinestockexchange.entities;

import com.lld.onlinestockexchange.enums.*;
import java.util.UUID;

public class Order {
    private final String orderId;
    private final String userId;
    private final String symbol;
    private final OrderSide side;
    private final OrderType type;
    private final double price;              // limit price. For MARKET: Double.MAX_VALUE (buy) or 0 (sell)
    private final int quantity;              // total requested
    private int filledQuantity;              // how much matched so far
    private OrderStatus status;
    private final long timestampMs;          // for FIFO tie-breaking in priority queue
    private double reservedCostPerUnit;      // FIX #1: how much was reserved per unit at placement time

    public Order(String userId, String symbol, OrderSide side, OrderType type,
                 double price, int quantity) {
        this.orderId = "ORD-" + UUID.randomUUID().toString().substring(0, 8);
        this.userId = userId;
        this.symbol = symbol;
        this.side = side;
        this.type = type;
        // MARKET orders: buy at any price (MAX_VALUE), sell at any price (0)
        // These sentinel values ensure market orders always match in the priority queue
        this.price = (type == OrderType.MARKET) ? (side == OrderSide.BUY ? Double.MAX_VALUE : 0) : price;
        this.quantity = quantity;
        this.filledQuantity = 0;
        this.status = OrderStatus.PENDING;
        this.timestampMs = System.currentTimeMillis();
        this.reservedCostPerUnit = 0; // set by StockExchange after reservation
    }

    public int getRemainingQuantity() { return quantity - filledQuantity; }

    // Called by OrderBook on each match. Updates filled count and status.
    public void fill(int qty) {
        filledQuantity += qty;
        status = (filledQuantity >= quantity) ? OrderStatus.FILLED : OrderStatus.PARTIALLY_FILLED;
    }

    public void cancel() { status = OrderStatus.CANCELLED; }

    // FIX #1: Store the actual reserved cost per unit so settlement and cancel
    // use the same value that was reserved, not a recalculated estimate.
    public double getReservedCostPerUnit() { return reservedCostPerUnit; }
    public void setReservedCostPerUnit(double cost) { this.reservedCostPerUnit = cost; }

    public String getOrderId() { return orderId; }
    public String getUserId() { return userId; }
    public String getSymbol() { return symbol; }
    public OrderSide getSide() { return side; }
    public OrderType getType() { return type; }
    public double getPrice() { return price; }
    public int getQuantity() { return quantity; }
    public int getFilledQuantity() { return filledQuantity; }
    public OrderStatus getStatus() { return status; }
    public long getTimestampMs() { return timestampMs; }

    @Override
    public String toString() {
        String priceStr = (type == OrderType.MARKET) ? "MARKET" : "Rs" + price;
        return side + " " + quantity + " " + symbol + " @ " + priceStr
                + " [filled=" + filledQuantity + " status=" + status + " id=" + orderId + "]";
    }
}
