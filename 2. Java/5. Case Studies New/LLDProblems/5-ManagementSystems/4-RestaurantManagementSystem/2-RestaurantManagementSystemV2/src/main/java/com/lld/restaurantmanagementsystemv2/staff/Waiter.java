package com.lld.restaurantmanagementsystemv2.staff;

import com.lld.restaurantmanagementsystemv2.enums.RestaurantEvent;
import com.lld.restaurantmanagementsystemv2.observer.RestaurantEventData;
import com.lld.restaurantmanagementsystemv2.observer.RestaurantObserver;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Waiter extends Staff implements RestaurantObserver {
    private final ExecutorService serveLoop;

    public Waiter(String id, String name) {
        super(id, name);
        this.serveLoop = Executors.newSingleThreadExecutor();
    }

    @Override
    public void onEvent(RestaurantEventData data) {
        if (data.getEvent() == RestaurantEvent.ORDER_READY && data.getReadyItem() != null) {
            var item = data.getReadyItem();
            serveLoop.submit(() -> {
                item.nextState(); // READY_FOR_PICKUP > SERVED
                System.out.println("[Waiter:" + getName() + "] Served " + item.getMenuItem().getName());
            });
        }
    }

    public void shutdown() { serveLoop.shutdown(); }
}
