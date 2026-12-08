package com.lld.onlinestockexchange.observer;

public class ConsolePriceNotifier implements PriceObserver {
    @Override
    public void onPriceUpdate(String symbol, double newPrice) {
        System.out.println("  [PRICE] " + symbol + " now Rs" + newPrice);
    }
}