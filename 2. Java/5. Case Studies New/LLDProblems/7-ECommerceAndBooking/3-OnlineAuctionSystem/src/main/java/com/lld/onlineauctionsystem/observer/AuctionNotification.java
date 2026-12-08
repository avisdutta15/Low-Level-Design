package com.lld.onlineauctionsystem.observer;

public class AuctionNotification {
    private final String type;
    private final String auctionId;
    private final String message;

    public AuctionNotification(String type, String auctionId, String message) {
        this.type = type;
        this.auctionId = auctionId;
        this.message = message;
    }

    public String getType() { return type; }
    public String getAuctionId() { return auctionId; }
    public String getMessage() { return message; }
}
