package com.lld.onlinestockexchange.observer;

import com.lld.onlinestockexchange.entities.Order;

public interface OrderObserver {
    void onOrderUpdate(Order order);
}