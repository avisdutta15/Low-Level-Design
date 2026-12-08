package com.lld.vendingmachine.entities;

import java.util.concurrent.atomic.AtomicInteger;

// A physical slot in the vending machine. Holds one product type with a quantity.
// CAS-based deduction: same pattern as InventoryManagement's StockEntry.
// Only one thread wins the last item -- no double-dispense.
public class Slot {
    private final String slotId;          // e.g., "A1", "B2"
    private final Product product;        // what this slot holds
    private final AtomicInteger quantity;  // CAS-based stock

    public Slot(String slotId, Product product, int initialQuantity) {
        this.slotId = slotId;
        this.product = product;
        this.quantity = new AtomicInteger(initialQuantity);
    }

    // CAS dispense: decrement stock atomically. Returns true if successful.
    // Same pattern as StockEntry.removeQuantity(1).
    public boolean tryDispense() {
        while (true) {
            int current = quantity.get();
            if (current <= 0) return false;                          // out of stock
            if (quantity.compareAndSet(current, current - 1)) return true;  // CAS win
        }
    }

    // Restock: add items to this slot
    public void addStock(int amount) {
        quantity.addAndGet(amount);
    }

    public String getSlotId() { return slotId; }
    public Product getProduct() { return product; }
    public int getQuantity() { return quantity.get(); }
}