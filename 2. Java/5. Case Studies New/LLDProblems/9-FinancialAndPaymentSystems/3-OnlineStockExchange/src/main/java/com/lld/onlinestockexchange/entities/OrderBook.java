package com.lld.onlinestockexchange.entities;

import com.lld.onlinestockexchange.enums.*;

import java.util.*;

// Per-symbol matching engine. Two priority queues: buy max-heap, sell min-heap.
//
// FIX #2: matchOrders now COLLECTS trades into a List<TradeRecord> and returns them.
// The caller (StockExchange) settles trades OUTSIDE the book lock.
// This prevents: book lock held -> acquire account locks -> deadlock.
//
// FIX #3: both-market-orders now use lastTradedPrice instead of 0.
public class OrderBook {
    private final String symbol;

    // Buy orders: highest price first (buyer willing to pay most gets matched first)
    // Tie-break: earliest timestamp (FIFO for same price -- fairness)
    private final PriorityQueue<Order> buyOrders = new PriorityQueue<>((a, b) -> {
        int cmp = Double.compare(b.getPrice(), a.getPrice());  // descending price
        return cmp != 0 ? cmp : Long.compare(a.getTimestampMs(), b.getTimestampMs());
    });

    // Sell orders: lowest price first (seller asking least gets matched first)
    // Tie-break: earliest timestamp
    private final PriorityQueue<Order> sellOrders = new PriorityQueue<>((a, b) -> {
        int cmp = Double.compare(a.getPrice(), b.getPrice());  // ascending price
        return cmp != 0 ? cmp : Long.compare(a.getTimestampMs(), b.getTimestampMs());
    });

    private final Object lock = new Object();  // per-book lock -- different symbols are independent
    private final Map<String, Order> orderIndex = new HashMap<>();  // orderId -> Order for cancel lookup

    // FIX #3: reference price for market-vs-market trades
    private double lastTradedPrice = 0;

    public OrderBook(String symbol) { this.symbol = symbol; }
    public String getSymbol() { return symbol; }

    public void setLastTradedPrice(double price) { this.lastTradedPrice = price; }

    // Add order to the appropriate queue, run matching, return list of trades.
    // FIX #2: trades are RETURNED, not settled via callback inside the lock.
    public List<TradeRecord> addOrder(Order order) {
        synchronized (lock) {
            orderIndex.put(order.getOrderId(), order);

            // Add to the correct queue based on side
            if (order.getSide() == OrderSide.BUY) buyOrders.add(order);
            else sellOrders.add(order);

            // Run matching -- returns trades to settle outside the lock
            return matchOrders();
        }
        // Lock released here. Caller settles trades without holding the book lock.
    }

    // Cancel a pending/partially filled order. Returns the order if found.
    public Order cancelOrder(String orderId) {
        synchronized (lock) {
            Order order = orderIndex.remove(orderId);

            // Can't cancel: not found or already filled
            if (order == null || order.getStatus() == OrderStatus.FILLED) {
                if (order != null) orderIndex.put(orderId, order);  // put back
                return null;
            }

            order.cancel();

            // Remove from queue. O(n) for PriorityQueue -- fine for interview.
            // Production: use TreeMap<Price, LinkedHashMap<OrderId, Order>> for O(log n).
            if (order.getSide() == OrderSide.BUY) buyOrders.remove(order);
            else sellOrders.remove(order);

            return order;
        }
    }

    // Core matching: while best buy price >= best sell price, execute trade.
    // Returns list of trades -- caller settles outside the lock.
    private List<TradeRecord> matchOrders() {
        List<TradeRecord> trades = new ArrayList<>();

        while (!buyOrders.isEmpty() && !sellOrders.isEmpty()) {
            Order buy = buyOrders.peek();
            Order sell = sellOrders.peek();

            // Skip cancelled orders still in the queue (lazy removal)
            if (buy.getStatus() == OrderStatus.CANCELLED) { buyOrders.poll(); continue; }
            if (sell.getStatus() == OrderStatus.CANCELLED) { sellOrders.poll(); continue; }

            // Price check: buy must be willing to pay >= sell's ask
            if (buy.getPrice() < sell.getPrice()) break;  // no match possible

            // Determine trade price:
            //   Normal: use sell (maker/resting) price -- standard exchange behavior
            //   Market sell + limit buy: use buy's price (the limit is the reference)
            //   Both market: use last traded price (FIX #3)
            double tradePrice;
            if (sell.getType() == OrderType.MARKET && buy.getType() == OrderType.MARKET) {
                tradePrice = lastTradedPrice;  // FIX #3: use reference price, not 0
            } else if (sell.getType() == OrderType.MARKET && buy.getType() == OrderType.LIMIT) {
                tradePrice = buy.getPrice();   // market sell matches at limit buy's price
            } else {
                tradePrice = sell.getPrice();  // default: maker (seller) price
            }

            // Trade quantity: smaller of the two remaining quantities
            int tradeQty = Math.min(buy.getRemainingQuantity(), sell.getRemainingQuantity());

            // Fill both orders (update filledQuantity and status)
            buy.fill(tradeQty);
            sell.fill(tradeQty);

            // Update reference price for future market-vs-market trades
            if (tradePrice > 0) lastTradedPrice = tradePrice;

            // Collect trade for settlement outside the lock
            trades.add(new TradeRecord(buy, sell, tradePrice, tradeQty));

            // Remove fully filled orders from their queues
            if (buy.getRemainingQuantity() == 0) buyOrders.poll();
            if (sell.getRemainingQuantity() == 0) sellOrders.poll();
        }

        return trades;
    }
}
