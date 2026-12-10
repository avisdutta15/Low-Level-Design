package com.lld.restaurantmanagementsystemv1.entities;

// V1: Waiter is a simple staff entity. Serves orders synchronously.
// V2 adds: Waiter implements RestaurantObserver, has SingleThreadExecutor
//          for async FIFO serving. No explicit serve call needed --
//          observer notification triggers it automatically.
public class Waiter extends Staff {
    public Waiter(String id, String name) {
        super(id, name);
    }

    // V1: synchronous serve. Called explicitly by Branch.
    // V2: Waiter.onEvent(ORDER_READY) -> serveLoop.submit(serve task) -- async, automatic.
    public void serveOrder(Order order) {
        System.out.printf("    [Waiter:%s] Serving order %s to table %s%n",
                getName(), order.getId().substring(0, 8), order.getTable().getId());
    }
}
