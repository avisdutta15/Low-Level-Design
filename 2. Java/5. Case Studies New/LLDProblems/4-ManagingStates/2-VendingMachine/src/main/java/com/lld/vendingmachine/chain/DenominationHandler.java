package com.lld.vendingmachine.chain;

import java.util.Map;

// Chain of Responsibility for change dispensing -- same pattern as ATM's CashHandler.
// Each handler has its own denomination and stock.
// Dispenses as many as stock allows, passes remainder to next smaller denomination.
public class DenominationHandler {
    private final int denomination;
    private int stock;
    private DenominationHandler next;

    public DenominationHandler(int denomination, int stock) {
        this.denomination = denomination;
        this.stock = stock;
    }

    public DenominationHandler setNext(DenominationHandler next) {
        this.next = next;
        return next;  // fluent chaining: h100.setNext(h50).setNext(h20)...
    }

    // Dispense change: use as many of this denomination as stock allows, pass rest to next
    public int dispense(int amount, Map<Integer, Integer> result) {
        if (amount <= 0) return 0;

        if (denomination <= amount && stock > 0) {
            int canDispense = Math.min(amount / denomination, stock);
            if (canDispense > 0) {
                result.put(denomination, canDispense);
                stock -= canDispense;
                amount -= canDispense * denomination;
            }
        }

        // Pass remainder to next handler
        if (amount > 0 && next != null) {
            return next.dispense(amount, result);
        }
        return amount;  // 0 = all dispensed, >0 = couldn't make exact change
    }

    public int getDenomination() { return denomination; }
    public int getStock() { return stock; }
    public void restock(int count) { stock += count; }
}