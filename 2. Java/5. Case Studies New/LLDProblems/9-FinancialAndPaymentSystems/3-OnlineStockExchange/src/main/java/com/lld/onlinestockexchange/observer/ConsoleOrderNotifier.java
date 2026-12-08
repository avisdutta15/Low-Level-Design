package com.lld.onlinestockexchange.observer;

import com.lld.onlinestockexchange.entities.Order;

public class ConsoleOrderNotifier implements OrderObserver {
    @Override
    public void onOrderUpdate(Order order) {
        System.out.println("  [ORDER] " + order);
    }
}