package com.lld.onlinestockexchange.observer;

public interface PriceObserver {
    void onPriceUpdate(String symbol, double newPrice);
}