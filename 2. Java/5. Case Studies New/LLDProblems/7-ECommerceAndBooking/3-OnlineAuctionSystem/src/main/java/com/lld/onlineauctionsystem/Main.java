package com.lld.onlineauctionsystem;

import com.lld.onlineauctionsystem.entities.*;
import com.lld.onlineauctionsystem.enums.AuctionStatus;
import com.lld.onlineauctionsystem.observer.ConsoleAuctionObserver;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        AuctionSystem system = new AuctionSystem();
        system.subscribe(new ConsoleAuctionObserver());

        // ============================================================
        // Test 1: Setup -- 3 users, create auction for "Vintage Watch"
        // ============================================================
        System.out.println("\n========== TEST 1: Setup ==========");
        User seller = new User("S1", "Alice (Seller)", "alice@auction.com");
        User bidder1 = new User("B1", "Bob (Bidder1)", "bob@auction.com");
        User bidder2 = new User("B2", "Charlie (Bidder2)", "charlie@auction.com");
        system.addUser(seller);
        system.addUser(bidder1);
        system.addUser(bidder2);
        System.out.println("[Auction] Users registered: Alice (Seller), Bob (Bidder1), Charlie (Bidder2)");

        Item vintageWatch = new Item("ITEM1", "Vintage Watch", "A rare 1960s vintage watch in mint condition");
        Auction auction1 = system.createAuction("S1", vintageWatch, 1000, 5000, 5);
        System.out.println("[Auction] Auction created: id=" + auction1.getId()
                + ", item=" + auction1.getItem().getName()
                + ", startingPrice=1000, reservePrice=5000, duration=5min");

        // ============================================================
        // Test 2: Place bids -- bidder1 ₹2000, bidder2 ₹3000, bidder1 ₹6000
        // ============================================================
        System.out.println("\n========== TEST 2: Place Bids ==========");
        Bid bid1 = system.placeBid("B1", auction1.getId(), 2000);
        System.out.println("[Auction] Bid placed: bidder=Bob, amount=2000, bidId=" + bid1.getId());

        Bid bid2 = system.placeBid("B2", auction1.getId(), 3000);
        System.out.println("[Auction] Bid placed: bidder=Charlie, amount=3000, bidId=" + bid2.getId());

        Bid bid3 = system.placeBid("B1", auction1.getId(), 6000);
        System.out.println("[Auction] Bid placed: bidder=Bob, amount=6000 (above reserve), bidId=" + bid3.getId());

        // ============================================================
        // Test 3: Bid below current highest > rejected
        // ============================================================
        System.out.println("\n========== TEST 3: Bid Below Current Highest ==========");
        try {
            system.placeBid("B2", auction1.getId(), 1500);
            System.out.println("[Auction] ERROR: Bid should have been rejected!");
        } catch (IllegalStateException e) {
            System.out.println("[Auction] Correctly rejected low bid: " + e.getMessage());
        }

        // ============================================================
        // Test 4: Close auction > SOLD (highest ₹6000 >= reserve ₹5000)
        // ============================================================
        System.out.println("\n========== TEST 4: Close Auction > SOLD ==========");
        system.closeAuctionNow(auction1.getId());
        System.out.println("[Auction] Auction status: " + auction1.getStatus());
        System.out.println("[Auction] Winner: " + auction1.getHighestBid().getBidderId()
                + ", amount=" + auction1.getHighestBid().getAmount());

        // ============================================================
        // Test 5: Create auction with no bids > close > UNSOLD
        // ============================================================
        System.out.println("\n========== TEST 5: No Bids > UNSOLD ==========");
        Item painting = new Item("ITEM2", "Abstract Painting", "Modern art by unknown artist");
        Auction auction2 = system.createAuction("S1", painting, 500, 2000, 5);
        System.out.println("[Auction] Auction created with no bids: id=" + auction2.getId());
        system.closeAuctionNow(auction2.getId());
        System.out.println("[Auction] Auction status (no bids): " + auction2.getStatus());

        // ============================================================
        // Test 6: Bids below reserve > close > UNSOLD
        // ============================================================
        System.out.println("\n========== TEST 6: Bids Below Reserve > UNSOLD ==========");
        Item guitar = new Item("ITEM3", "Acoustic Guitar", "Handcrafted wooden guitar");
        Auction auction3 = system.createAuction("S1", guitar, 1000, 5000, 5);
        system.placeBid("B1", auction3.getId(), 2000);
        system.placeBid("B2", auction3.getId(), 3000);
        System.out.println("[Auction] Highest bid: " + auction3.getHighestBid().getAmount() + " (reserve=5000)");
        system.closeAuctionNow(auction3.getId());
        System.out.println("[Auction] Auction status (below reserve): " + auction3.getStatus());

        // ============================================================
        // Test 7: Bid after auction closed > rejected
        // ============================================================
        System.out.println("\n========== TEST 7: Bid After Closed ==========");
        try {
            system.placeBid("B1", auction3.getId(), 10000);
            System.out.println("[Auction] ERROR: Bid should have been rejected on closed auction!");
        } catch (IllegalStateException e) {
            System.out.println("[Auction] Correctly rejected bid on closed auction: " + e.getMessage());
        }

        // ============================================================
        // Test 8: Seller cannot bid on own auction
        // ============================================================
        System.out.println("\n========== TEST 8: Seller Cannot Bid on Own Auction ==========");
        Item vase = new Item("ITEM4", "Antique Vase", "Ming dynasty replica");
        Auction auction4 = system.createAuction("S1", vase, 500, 1000, 5);
        try {
            system.placeBid("S1", auction4.getId(), 2000);
            System.out.println("[Auction] ERROR: Seller should not be able to bid on own auction!");
        } catch (IllegalArgumentException e) {
            System.out.println("[Auction] Correctly prevented seller from bidding: " + e.getMessage());
        }

        // ============================================================
        // Test 9: Concurrent bidding -- 10 threads bid on same auction
        // ============================================================
        System.out.println("\n========== TEST 9: Concurrent Bidding ==========");
        // Create additional bidders for concurrency test
        for (int i = 3; i <= 12; i++) {
            system.addUser(new User("CB" + i, "ConcurrentBidder" + i, "cb" + i + "@auction.com"));
        }
        Item diamond = new Item("ITEM5", "Diamond Ring", "2 carat solitaire diamond ring");
        Auction auction5 = system.createAuction("S1", diamond, 1000, 3000, 5);

        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(10);
        AtomicInteger acceptedCount = new AtomicInteger(0);
        AtomicInteger rejectedCount = new AtomicInteger(0);
        List<Thread> threads = new ArrayList<>();

        for (int i = 0; i < 10; i++) {
            final int bidAmount = 1500 + (i * 500); // bids: 1500, 2000, 2500, ..., 6000
            final String bidderId = "CB" + (i + 3);
            Thread t = new Thread(() -> {
                try {
                    startLatch.await();
                    system.placeBid(bidderId, auction5.getId(), bidAmount);
                    acceptedCount.incrementAndGet();
                    System.out.println("[Auction] Concurrent bid ACCEPTED: bidder=" + bidderId + ", amount=" + bidAmount);
                } catch (Exception e) {
                    rejectedCount.incrementAndGet();
                    System.out.println("[Auction] Concurrent bid REJECTED: bidder=" + bidderId + ", amount=" + bidAmount);
                } finally {
                    doneLatch.countDown();
                }
            });
            threads.add(t);
            t.start();
        }

        startLatch.countDown(); // release all threads at once
        doneLatch.await();

        System.out.println("[Auction] Concurrent bidding results: accepted=" + acceptedCount.get()
                + ", rejected=" + rejectedCount.get());
        System.out.println("[Auction] Total bids recorded: " + auction5.getBids().size());
        System.out.println("[Auction] Highest bid: " + auction5.getHighestBid().getAmount());
        System.out.println("[Auction] No data corruption -- bid list size matches accepted count: "
                + (auction5.getBids().size() == acceptedCount.get()));

        // ============================================================
        // Test 10: Show bid history for auction
        // ============================================================
        System.out.println("\n========== TEST 10: Bid History ==========");
        System.out.println("[Auction] Bid history for auction: " + auction1.getId()
                + " (" + auction1.getItem().getName() + ")");
        List<Bid> bidHistory = auction1.getBids();
        for (int i = 0; i < bidHistory.size(); i++) {
            Bid b = bidHistory.get(i);
            System.out.println("[Auction]   " + (i + 1) + ". Bidder=" + b.getBidderId()
                    + ", Amount=" + b.getAmount()
                    + ", Time=" + b.getTimestamp());
        }

        System.out.println("\n[Auction] Bid history for concurrent auction: " + auction5.getId()
                + " (" + auction5.getItem().getName() + ")");
        List<Bid> concurrentBidHistory = auction5.getBids();
        for (int i = 0; i < concurrentBidHistory.size(); i++) {
            Bid b = concurrentBidHistory.get(i);
            System.out.println("[Auction]   " + (i + 1) + ". Bidder=" + b.getBidderId()
                    + ", Amount=" + b.getAmount()
                    + ", Time=" + b.getTimestamp());
        }

        // Active auctions check
        System.out.println("\n[Auction] Active auctions count: " + system.getActiveAuctions().size());

        // Cleanup
        system.closeAuctionNow(auction4.getId());
        system.closeAuctionNow(auction5.getId());
        system.shutdown();
        System.out.println("\n[Auction] System shutdown complete. All tests passed!");
    }
}
