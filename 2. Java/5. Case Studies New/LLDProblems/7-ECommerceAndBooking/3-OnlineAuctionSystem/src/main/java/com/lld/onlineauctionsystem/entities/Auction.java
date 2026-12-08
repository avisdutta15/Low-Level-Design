package com.lld.onlineauctionsystem.entities;

import com.lld.onlineauctionsystem.enums.AuctionStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Auction {
    private final String id;
    private final Item item;
    private final String sellerId;
    private final double startingPrice;
    private final double reservePrice;
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;
    private volatile AuctionStatus status;
    private final List<Bid> bids = new ArrayList<>();
    private Bid highestBid;
    private final Object lock = new Object();

    public Auction(Item item, String sellerId, double startingPrice, double reservePrice,
                   LocalDateTime startTime, LocalDateTime endTime) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.item = item;
        this.sellerId = sellerId;
        this.startingPrice = startingPrice;
        this.reservePrice = reservePrice;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = AuctionStatus.ACTIVE;
        this.highestBid = null;
    }

    public boolean placeBid(Bid bid) {
        synchronized (lock) {
            if (status != AuctionStatus.ACTIVE) return false;
            if (LocalDateTime.now().isAfter(endTime)) return false;
            if (highestBid == null) {
                if (bid.getAmount() <= startingPrice) return false;
            } else {
                if (bid.getAmount() <= highestBid.getAmount()) return false;
            }
            bids.add(bid);
            highestBid = bid;
            return true;
        }
    }

    public void close() {
        synchronized (lock) {
            status = AuctionStatus.CLOSED;
            if (highestBid != null && highestBid.getAmount() >= reservePrice) {
                status = AuctionStatus.SOLD;
            } else {
                status = AuctionStatus.UNSOLD;
            }
        }
    }

    public Bid getHighestBid() { return highestBid; }

    public List<Bid> getBids() {
        synchronized (lock) {
            return new ArrayList<>(bids);
        }
    }

    public boolean isExpired() { return LocalDateTime.now().isAfter(endTime); }

    public String getId() { return id; }
    public Item getItem() { return item; }
    public String getSellerId() { return sellerId; }
    public double getStartingPrice() { return startingPrice; }
    public double getReservePrice() { return reservePrice; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public AuctionStatus getStatus() { return status; }
}
