package com.lld.onlineauctionsystem.observer;

public class ConsoleAuctionObserver implements AuctionObserver {
    @Override
    public void onEvent(AuctionNotification notification) {
        System.out.println("[Auction] " + notification.getType() + " | " + notification.getAuctionId() + " | " + notification.getMessage());
    }
}
