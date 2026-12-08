package com.lld.vendingmachine.entities;

import com.lld.vendingmachine.observer.InventoryObserver;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

// Slot registry. Tracks all products, supports restock, fires low-stock alerts.
public class Inventory {
    private final Map<String, Slot> slots = new LinkedHashMap<>();  // slotId -> Slot
    private final CopyOnWriteArrayList<InventoryObserver> observers = new CopyOnWriteArrayList<>();

    public void addObserver(InventoryObserver o) { observers.add(o); }

    // Register a new slot with a product and initial stock
    public void addSlot(String slotId, Product product, int initialQuantity) {
        slots.put(slotId, new Slot(slotId, product, initialQuantity));
    }

    public Slot getSlot(String slotId) { return slots.get(slotId); }

    // CAS dispense + low-stock check
    public boolean tryDispense(String slotId) {
        Slot slot = slots.get(slotId);
        if (slot == null) return false;

        boolean success = slot.tryDispense();  // CAS decrement
        if (success) {
            // Check low stock after dispense
            int remaining = slot.getQuantity();
            int threshold = slot.getProduct().getLowStockThreshold();
            if (remaining <= threshold) {
                for (InventoryObserver o : observers) {
                    try {
                        o.onLowStock(slot.getSlotId(), slot.getProduct().getName(),
                                remaining, threshold);
                    } catch (Exception ignored) {}
                }
            }
        }
        return success;
    }

    // Restock a slot
    public void restock(String slotId, int quantity) {
        Slot slot = slots.get(slotId);
        if (slot == null) {
            System.out.println("  [Error] Slot " + slotId + " not found.");
            return;
        }
        slot.addStock(quantity);
        System.out.println("  Restocked " + slotId + " (" + slot.getProduct().getName()
                + "): +" + quantity + ", total " + slot.getQuantity());
    }

    // Display all slots
    public void displayInventory() {
        System.out.println("--- Inventory ---");
        for (Slot slot : slots.values()) {
            String status = slot.getQuantity() > 0 ? "qty: " + slot.getQuantity() : "OUT OF STOCK";
            System.out.printf("  %-4s %-15s Rs %-5d [%s]%n",
                    slot.getSlotId(), slot.getProduct().getName(),
                    slot.getProduct().getPriceRs(), status);
        }
    }
}