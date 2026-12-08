package com.lld.vendingmachine.chain;

import java.util.Map;

// Chain of Responsibility for cash change dispensing.
// Each handler represents one denomination with its own stock.
// Dispenses as many as possible, passes remainder to next handler.
// V1 used a simple greedy loop -- V2 adds per-denomination stock tracking.
public class DenominationHandler {
    private final int denomination;
    private int stock;                      // how many coins/notes of this denomination
    private DenominationHandler next;       // next handler in chain (smaller denomination)

    public DenominationHandler(int denomination, int stock) {
        this.denomination = denomination;
        this.stock = stock;
    }

    // Set the next handler in the chain
    public DenominationHandler setNext(DenominationHandler next) {
        this.next = next;
        return next;  // fluent API for chaining: h100.setNext(h50).setNext(h20)...
    }

    // Dispense change: use as many of this denomination as possible, pass rest to next
    public int dispense(int amount, Map<Integer, Integer> result) {
        if (amount <= 0) return 0;

        if (denomination <= amount && stock > 0) {
            int needed = amount / denomination;             // how many we'd ideally use
            int canDispense = Math.min(needed, stock);      // limited by stock
            if (canDispense > 0) {
                result.put(denomination, canDispense);
                stock -= canDispense;                       // deduct from stock
                amount -= canDispense * denomination;       // reduce remaining
            }
        }

        // Pass remainder to next handler
        if (amount > 0 && next != null) {
            return next.dispense(amount, result);
        }

        return amount;  // whatever couldn't be dispensed (0 = success)
    }

    public int getDenomination() { return denomination; }
    public int getStock() { return stock; }

    // Restock this denomination
    public void restock(int count) { this.stock += count; }
}