package com.lld.restaurantmanagementsystemv1.entities;

// V1: Chef is a simple staff entity. Prepares orders synchronously.
// V2 adds: chef runs in a thread pool pulling from a BlockingQueue.
public class Chef extends Staff {
    public Chef(String id, String name) {
        super(id, name);
    }

    // V1: synchronous prepare. Caller blocks until done.
    // V2: chef.prepareItem() runs in a thread pool loop (async).
    public void prepareOrder(Order order) {
        System.out.printf("    [Chef:%s] Preparing order %s (%d items)%n",
                getName(), order.getId().substring(0, 8), order.getItems().size());
        // Simulate cooking time
        try { Thread.sleep(100); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        System.out.printf("    [Chef:%s] Order %s ready!%n", getName(), order.getId().substring(0, 8));
    }
}
