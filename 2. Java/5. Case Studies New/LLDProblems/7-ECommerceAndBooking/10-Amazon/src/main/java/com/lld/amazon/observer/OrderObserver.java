package com.lld.amazon.observer;

public interface OrderObserver {
    void onEvent(OrderNotification notification);
}
