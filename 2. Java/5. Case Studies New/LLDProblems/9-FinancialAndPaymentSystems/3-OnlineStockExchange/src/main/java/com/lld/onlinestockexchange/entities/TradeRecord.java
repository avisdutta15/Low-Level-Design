package com.lld.onlinestockexchange.entities;

// FIX #2: Immutable record of a single trade.
// Collected inside OrderBook lock, settled OUTSIDE the lock.
// This prevents holding the book lock while acquiring account locks (deadlock risk).
public class TradeRecord {
    private final Order buyOrder;
    private final Order sellOrder;
    private final double tradePrice;
    private final int tradeQty;

    public TradeRecord(Order buyOrder, Order sellOrder, double tradePrice, int tradeQty) {
        this.buyOrder = buyOrder;
        this.sellOrder = sellOrder;
        this.tradePrice = tradePrice;
        this.tradeQty = tradeQty;
    }

    public Order getBuyOrder() { return buyOrder; }
    public Order getSellOrder() { return sellOrder; }
    public double getTradePrice() { return tradePrice; }
    public int getTradeQty() { return tradeQty; }
}
