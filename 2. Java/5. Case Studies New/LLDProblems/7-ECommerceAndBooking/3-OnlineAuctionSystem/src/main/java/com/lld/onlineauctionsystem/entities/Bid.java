package com.lld.onlineauctionsystem.entities;

import java.time.LocalDateTime;
import java.util.UUID;

public class Bid {
    private final String id;
    private final String bidderId;
    private final String auctionId;
    private final double amount;
    private final LocalDateTime timestamp;

    public Bid(String bidderId, String auctionId, double amount) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.bidderId = bidderId;
        this.auctionId = auctionId;
        this.amount = amount;
        this.timestamp = LocalDateTime.now();
    }

    public String getId() { return id; }
    public String getBidderId() { return bidderId; }
    public String getAuctionId() { return auctionId; }
    public double getAmount() { return amount; }
    public LocalDateTime getTimestamp() { return timestamp; }
}
