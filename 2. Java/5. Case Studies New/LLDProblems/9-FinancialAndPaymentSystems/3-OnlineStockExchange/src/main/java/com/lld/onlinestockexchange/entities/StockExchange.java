package com.lld.onlinestockexchange.entities;

import com.lld.onlinestockexchange.enums.*;
import com.lld.onlinestockexchange.observer.*;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

// Facade: single entry point for all trading operations.
//
// Flow: validate -> reserve funds/shares -> submit to OrderBook -> settle trades -> notify
//
// FIX #1: reservedCostPerUnit stored on Order for consistent reserve/release/settle.
// FIX #2: trades collected inside book lock, settled OUTSIDE (no nested locks).
// FIX #3: both-market price uses lastTradedPrice via OrderBook.
// FIX #5: notifications only from settleTrade + explicit PENDING notification.
public class StockExchange {

    // One OrderBook per stock symbol -- different symbols trade independently
    private final ConcurrentHashMap<String, OrderBook> orderBooks = new ConcurrentHashMap<>();

    // User registry -- userId -> UserAccount
    private final ConcurrentHashMap<String, UserAccount> accounts = new ConcurrentHashMap<>();

    // Last traded price per symbol -- used for market order cost estimation
    private final ConcurrentHashMap<String, Double> lastTradedPrice = new ConcurrentHashMap<>();

    // Reverse lookup: orderId -> symbol (for cancel)
    private final ConcurrentHashMap<String, String> orderToSymbol = new ConcurrentHashMap<>();

    // Observers for order status changes (FILLED, PARTIALLY_FILLED, CANCELLED)
    private final CopyOnWriteArrayList<OrderObserver> orderObservers = new CopyOnWriteArrayList<>();

    // Per-symbol price observers (notified after each trade)
    private final ConcurrentHashMap<String, CopyOnWriteArrayList<PriceObserver>> priceObservers = new ConcurrentHashMap<>();

    // -- Setup ---------------------------------------------------------------

    public void registerUser(String userId, String name, double initialBalance) {
        accounts.put(userId, new UserAccount(userId, name, initialBalance));
    }

    // Add shares to a user's portfolio (simulates IPO, transfer, or test setup)
    public void addStock(String userId, String symbol, int quantity) {
        UserAccount account = accounts.get(userId);
        if (account == null) throw new IllegalArgumentException("User not found: " + userId);
        synchronized (account) {
            account.addShares(symbol, quantity);
        }
        // Ensure an OrderBook exists for this symbol
        orderBooks.putIfAbsent(symbol, new OrderBook(symbol));
    }

    public void addOrderObserver(OrderObserver o) { orderObservers.add(o); }

    public void subscribeToPriceUpdates(String symbol, PriceObserver o) {
        priceObservers.computeIfAbsent(symbol, k -> new CopyOnWriteArrayList<>()).add(o);
    }

    public double getLastTradedPrice(String symbol) {
        return lastTradedPrice.getOrDefault(symbol, 0.0);
    }

    // -- Place Order ---------------------------------------------------------
    //
    // 1. Validate user exists
    // 2. Reserve funds (buy) or shares (sell) -- prevents overselling
    // 3. Submit to OrderBook -- matching happens inside book lock
    // 4. Settle trades OUTSIDE book lock (FIX #2)
    // 5. Notify observers

    public String placeOrder(String userId, String symbol, OrderSide side,
                              OrderType type, double price, int quantity) {
        UserAccount account = accounts.get(userId);
        if (account == null) throw new IllegalArgumentException("User not found: " + userId);

        // Ensure OrderBook exists for this symbol
        orderBooks.putIfAbsent(symbol, new OrderBook(symbol));
        OrderBook book = orderBooks.get(symbol);

        // Sync the book's last traded price from our global map
        // (FIX #3: so market-vs-market trades have a reference price)
        Double ltp = lastTradedPrice.get(symbol);
        if (ltp != null) book.setLastTradedPrice(ltp);

        Order order = new Order(userId, symbol, side, type, price, quantity);

        // -- Validate and reserve -----------------------------------------------
        synchronized (account) {
            if (side == OrderSide.BUY) {
                // Calculate how much to reserve per unit:
                //   LIMIT: use the limit price (maximum the buyer will pay)
                //   MARKET: estimate using last traded price * 1.1 buffer
                double costPerUnit;
                if (type == OrderType.MARKET) {
                    double refPrice = lastTradedPrice.getOrDefault(symbol, 100.0);
                    costPerUnit = refPrice * 1.1;  // 10% buffer for market volatility
                } else {
                    costPerUnit = price;
                }

                double totalCost = costPerUnit * quantity;
                if (!account.reserveFunds(totalCost)) {
                    System.out.println("  [REJECTED] Insufficient funds for " + order);
                    return null;
                }

                // FIX #1: store reserved cost per unit on the order
                // This is used in settlement (to calculate savings) and cancel (to release)
                order.setReservedCostPerUnit(costPerUnit);

            } else { // SELL
                // Reserve shares -- prevents selling shares you don't have
                if (!account.reserveShares(symbol, quantity)) {
                    System.out.println("  [REJECTED] Insufficient shares for " + order);
                    return null;
                }
            }
        }

        // Track order -> symbol mapping for cancel
        orderToSymbol.put(order.getOrderId(), symbol);

        // -- Submit to OrderBook ------------------------------------------------
        // FIX #2: addOrder returns trades (collected inside lock).
        // We settle them HERE, outside the book lock.
        List<TradeRecord> trades = book.addOrder(order);

        // -- Settle trades outside the book lock (FIX #2) -----------------------
        for (TradeRecord trade : trades) {
            settleTrade(trade, symbol);
        }

        // -- Notify: only if order is still PENDING after matching (FIX #5) -----
        // If the order was filled or partially filled, settleTrade already notified.
        // We only notify here for orders that entered the book without any match.
        if (order.getStatus() == OrderStatus.PENDING) {
            notifyOrderObservers(order);
        }

        return order.getOrderId();
    }

    // -- Cancel Order --------------------------------------------------------
    //
    // 1. Find the order in the book
    // 2. Cancel it (remove from queue)
    // 3. Release reserved funds/shares for the remaining (unfilled) quantity
    // 4. Notify observers

    public boolean cancelOrder(String orderId) {
        String symbol = orderToSymbol.get(orderId);
        if (symbol == null) return false;

        OrderBook book = orderBooks.get(symbol);
        if (book == null) return false;

        Order order = book.cancelOrder(orderId);
        if (order == null) return false;

        // Release reservation for the remaining (unfilled) quantity
        UserAccount account = accounts.get(order.getUserId());
        synchronized (account) {
            if (order.getSide() == OrderSide.BUY) {
                // FIX #1: use the stored reservedCostPerUnit, not recalculated estimate
                double releaseAmount = order.getReservedCostPerUnit() * order.getRemainingQuantity();
                account.releaseFunds(releaseAmount);
            } else {
                account.releaseShares(symbol, order.getRemainingQuantity());
            }
        }

        notifyOrderObservers(order);
        return true;
    }

    // -- Trade Settlement ----------------------------------------------------
    //
    // Called OUTSIDE the book lock (FIX #2).
    // Locks both accounts in userId order to prevent deadlock.
    //
    // For each trade:
    //   Buyer:  deduct reserved funds, receive shares, release savings if limit price > trade price
    //   Seller: deduct reserved shares, receive cash

    private void settleTrade(TradeRecord trade, String symbol) {
        Order buyOrder = trade.getBuyOrder();
        Order sellOrder = trade.getSellOrder();
        double tradePrice = trade.getTradePrice();
        int tradeQty = trade.getTradeQty();

        UserAccount buyer = accounts.get(buyOrder.getUserId());
        UserAccount seller = accounts.get(sellOrder.getUserId());
        double tradeCost = tradePrice * tradeQty;

        // Lock accounts in userId alphabetical order to prevent deadlock.
        // If Alice and Bob trade, always lock Alice first regardless of who is buyer.
        UserAccount first = buyer.getUserId().compareTo(seller.getUserId()) < 0 ? buyer : seller;
        UserAccount second = first == buyer ? seller : buyer;

        synchronized (first) {
            synchronized (second) {
                // Buyer: deduct the actual cost from reserved funds, receive shares
                buyer.deductReservedFunds(tradeCost);
                buyer.addShares(symbol, tradeQty);

                // FIX #1: release savings using stored reservedCostPerUnit
                // If buyer reserved Rs 155/share but trade executed at Rs 150, release Rs 5/share
                double savings = (buyOrder.getReservedCostPerUnit() - tradePrice) * tradeQty;
                if (savings > 0.001) {
                    buyer.releaseFunds(savings);
                }

                // Seller: deduct reserved shares, receive cash proceeds
                seller.deductReservedShares(symbol, tradeQty);
                seller.addFunds(tradeCost);
            }
        }

        // Update global last traded price
        lastTradedPrice.put(symbol, tradePrice);

        // FIX #5: notify from settlement only (not duplicated in placeOrder)
        notifyOrderObservers(buyOrder);
        notifyOrderObservers(sellOrder);
        notifyPriceObservers(symbol, tradePrice);

        System.out.println("  [TRADE] " + tradeQty + " " + symbol + " @ Rs" + tradePrice
                + " | buyer=" + buyer.getName() + " seller=" + seller.getName());
    }

    // -- Notifications -------------------------------------------------------

    private void notifyOrderObservers(Order order) {
        for (OrderObserver o : orderObservers)
            try { o.onOrderUpdate(order); } catch (Exception ignored) {}
    }

    private void notifyPriceObservers(String symbol, double newPrice) {
        CopyOnWriteArrayList<PriceObserver> observers = priceObservers.get(symbol);
        if (observers == null) return;
        for (PriceObserver o : observers)
            try { o.onPriceUpdate(symbol, newPrice); } catch (Exception ignored) {}
    }

    public UserAccount getAccount(String userId) { return accounts.get(userId); }
}
