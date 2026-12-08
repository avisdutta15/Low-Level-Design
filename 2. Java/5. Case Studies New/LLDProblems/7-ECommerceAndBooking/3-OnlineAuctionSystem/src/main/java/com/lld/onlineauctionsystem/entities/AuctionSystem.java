package com.lld.onlineauctionsystem.entities;

import com.lld.onlineauctionsystem.enums.AuctionStatus;
import com.lld.onlineauctionsystem.observer.AuctionNotification;
import com.lld.onlineauctionsystem.observer.AuctionObserver;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.*;
import java.util.stream.Collectors;

public class AuctionSystem {
    private final ConcurrentHashMap<String, User> users = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Auction> auctions = new ConcurrentHashMap<>();
    private final CopyOnWriteArrayList<AuctionObserver> observers = new CopyOnWriteArrayList<>();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);

    public void addUser(User user) {
        users.put(user.getId(), user);
    }

    public void subscribe(AuctionObserver observer) {
        observers.add(observer);
    }

    public Auction createAuction(String sellerId, Item item, double startingPrice,
                                  double reservePrice, long durationMinutes) {
        if (!users.containsKey(sellerId)) {
            throw new IllegalArgumentException("[Auction] Seller not found: " + sellerId);
        }
        LocalDateTime startTime = LocalDateTime.now();
        LocalDateTime endTime = startTime.plusMinutes(durationMinutes);
        Auction auction = new Auction(item, sellerId, startingPrice, reservePrice, startTime, endTime);
        auctions.put(auction.getId(), auction);

        scheduler.schedule(() -> closeAuction(auction.getId()), durationMinutes, TimeUnit.MINUTES);

        notifyObservers(new AuctionNotification("AUCTION_CREATED", auction.getId(),
                "Auction created for item: " + item.getName() + " by seller: " + users.get(sellerId).getName()));
        return auction;
    }

    public Bid placeBid(String bidderId, String auctionId, double amount) {
        if (!users.containsKey(bidderId)) {
            throw new IllegalArgumentException("[Auction] Bidder not found: " + bidderId);
        }
        Auction auction = auctions.get(auctionId);
        if (auction == null) {
            throw new IllegalArgumentException("[Auction] Auction not found: " + auctionId);
        }
        if (auction.getSellerId().equals(bidderId)) {
            throw new IllegalArgumentException("[Auction] Seller cannot bid on own auction");
        }

        Bid previousHighest = auction.getHighestBid();
        Bid bid = new Bid(bidderId, auctionId, amount);

        if (!auction.placeBid(bid)) {
            throw new IllegalStateException("[Auction] Bid rejected: amount=" + amount + " on auction=" + auctionId);
        }

        // Notify previous highest bidder they have been outbid
        if (previousHighest != null) {
            notifyObservers(new AuctionNotification("OUTBID", auctionId,
                    "Bidder " + users.get(previousHighest.getBidderId()).getName()
                            + " has been outbid by " + users.get(bidderId).getName()
                            + " with amount: " + amount));
        }

        notifyObservers(new AuctionNotification("BID_PLACED", auctionId,
                "Bid of " + amount + " placed by " + users.get(bidderId).getName()));
        return bid;
    }

    public void closeAuction(String auctionId) {
        Auction auction = auctions.get(auctionId);
        if (auction == null) return;
        if (auction.getStatus() != AuctionStatus.ACTIVE) return;

        auction.close();

        if (auction.getStatus() == AuctionStatus.SOLD) {
            Bid winningBid = auction.getHighestBid();
            notifyObservers(new AuctionNotification("AUCTION_SOLD", auctionId,
                    "Auction SOLD! Winner: " + users.get(winningBid.getBidderId()).getName()
                            + " with bid: " + winningBid.getAmount()));
        } else {
            notifyObservers(new AuctionNotification("AUCTION_UNSOLD", auctionId,
                    "Auction UNSOLD. Reserve price not met or no bids."));
        }
    }

    public void closeAuctionNow(String auctionId) {
        closeAuction(auctionId);
    }

    public Auction getAuction(String id) {
        return auctions.get(id);
    }

    public List<Auction> getActiveAuctions() {
        return auctions.values().stream()
                .filter((auction) -> auction.getStatus() == AuctionStatus.ACTIVE)
                .collect(Collectors.toList());
    }

    public void shutdown() {
        scheduler.shutdownNow();
    }

    private void notifyObservers(AuctionNotification notification) {
        for (AuctionObserver observer : observers) {
            observer.onEvent(notification);
        }
    }
}
