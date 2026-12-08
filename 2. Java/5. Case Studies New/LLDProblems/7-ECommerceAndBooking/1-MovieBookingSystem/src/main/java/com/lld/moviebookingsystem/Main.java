package com.lld.moviebookingsystem;

import com.lld.moviebookingsystem.entities.*;
import com.lld.moviebookingsystem.enums.SeatType;
import com.lld.moviebookingsystem.payment.UPIPayment;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        BookingService service = new BookingService();

        // Setup
        Movie movie = new Movie("M1", "Interstellar", 169, "Sci-Fi");
        service.addMovie(movie);

        Theater theater = new Theater("T1", "PVR Orion", "Bangalore");
        Screen screen = new Screen("S1", "Screen 1", 6, 8); // 6 rows × 8 seats = 48 seats
        theater.addScreen(screen);
        service.addTheater(theater);

        Map<SeatType, Double> pricing = Map.of(
                SeatType.VIP, 500.0,
                SeatType.PREMIUM, 350.0,
                SeatType.REGULAR, 200.0);

        LocalDateTime showTime = LocalDateTime.now().plusHours(3);
        Show show = new Show("SH1", movie, screen, showTime, pricing);
        service.addShow(show);

        service.addUser(new User("alice", "Alice", "alice@email.com"));
        service.addUser(new User("bob", "Bob", "bob@email.com"));
        service.addUser(new User("charlie", "Charlie", "charlie@email.com"));

        // === Test 1: Browse available seats ===
        System.out.println("=== Available Seats ===\n");
        List<ShowSeat> available = service.getAvailableSeats("SH1");
        System.out.println("Total available: " + available.size());
        System.out.println("VIP (row A,B): " + available.stream().filter(s -> s.getType() == SeatType.VIP).count());
        System.out.println("Premium (row C,D): " + available.stream().filter(s -> s.getType() == SeatType.PREMIUM).count());
        System.out.println("Regular (row E,F): " + available.stream().filter(s -> s.getType() == SeatType.REGULAR).count());

        // === Test 2: Lock + Confirm (happy path) ===
        System.out.println("\n=== Lock + Confirm ===\n");
        boolean locked = service.lockSeats("alice", "SH1", List.of("A1", "A2"));
        System.out.println("Alice locked A1,A2: " + locked);

        Booking booking = service.confirmBooking("alice", "SH1", List.of("A1", "A2"), new UPIPayment("alice@upi"));
        System.out.println("Booking: " + booking.getId() + " | Seats: " + booking.getSeatIds() + " | Total: ₹" + booking.getTotal());

        // === Test 3: Race condition -- two users lock same seat ===
        System.out.println("\n=== Race Condition: Same Seat ===\n");
        boolean bobLocked = service.lockSeats("bob", "SH1", List.of("B1"));
        System.out.println("Bob locked B1: " + bobLocked);

        boolean charlieLocked = service.lockSeats("charlie", "SH1", List.of("B1"));
        System.out.println("Charlie locked B1: " + charlieLocked + " (expected false -- Bob has it)");

        // Bob confirms
        service.confirmBooking("bob", "SH1", List.of("B1"), new UPIPayment("bob@upi"));

        // === Test 4: Multi-seat lock with rollback ===
        System.out.println("\n=== Multi-seat Rollback ===\n");
        // Charlie tries C1, C2, B1 (B1 is booked by Bob)
        boolean multiLock = service.lockSeats("charlie", "SH1", List.of("C1", "C2", "B1"));
        System.out.println("Charlie locked C1,C2,B1: " + multiLock + " (expected false -- B1 taken, C1,C2 rolled back)");

        // Verify C1 is available again after rollback
        boolean c1Available = show.getSeat("C1").isAvailable();
        System.out.println("C1 available after rollback: " + c1Available);

        // === Test 5: Lock expires (simulate) ===
        System.out.println("\n=== Lock Expiry ===\n");
        // Charlie locks D1 with a very short TTL (we'll manually expire it)
        service.lockSeats("charlie", "SH1", List.of("D1"));
        System.out.println("Charlie locked D1");
        System.out.println("D1 status: " + show.getSeat("D1").getStatus());

        // Cancel lock (simulates expiry or user cancellation)
        service.cancelLock("charlie", "SH1", List.of("D1"));
        System.out.println("After cancel -- D1 available: " + show.getSeat("D1").isAvailable());

        // === Test 6: Confirm with expired lock ===
        System.out.println("\n=== Confirm Expired Lock ===\n");
        service.lockSeats("charlie", "SH1", List.of("E1"));
        // Manually expire the lock for testing
        // (In production, the cleanup thread handles this)
        service.cancelLock("charlie", "SH1", List.of("E1")); // simulate expiry
        try {
            service.confirmBooking("charlie", "SH1", List.of("E1"), new UPIPayment("charlie@upi"));
        } catch (RuntimeException e) {
            System.out.println("Expected: " + e.getMessage());
        }

        // === Test 7: Concurrent booking -- 10 threads race for same seats ===
        System.out.println("\n=== Concurrent Booking Race (10 threads, seats F1-F4) ===\n");
        ExecutorService executor = Executors.newFixedThreadPool(10);
        AtomicInteger wins = new AtomicInteger(0);
        AtomicInteger losses = new AtomicInteger(0);

        for (int i = 0; i < 10; i++) {
            int idx = i;
            String threadUser = "user" + idx;
            service.addUser(new User(threadUser, "User" + idx, threadUser + "@email.com"));

            executor.submit(() -> {
                boolean success = service.lockSeats(threadUser, "SH1", List.of("F1", "F2", "F3", "F4"));
                if (success) {
                    wins.incrementAndGet();
                    try {
                        service.confirmBooking(threadUser, "SH1", List.of("F1", "F2", "F3", "F4"),
                                new UPIPayment(threadUser + "@upi"));
                        System.out.println("[" + threadUser + "] BOOKED F1-F4 ✓");
                    } catch (RuntimeException e) {
                        System.out.println("[" + threadUser + "] Confirm failed: " + e.getMessage());
                    }
                } else {
                    losses.incrementAndGet();
                }
            });
        }

        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);
        System.out.println("Winners: " + wins.get() + " | Losers: " + losses.get());
        System.out.println("Expected: exactly 1 winner, 9 losers");

        // === Final seat count ===
        System.out.println("\n=== Final Available Seats ===\n");
        available = service.getAvailableSeats("SH1");
        System.out.println("Available: " + available.size() + " / 48");

        service.shutdown();
    }
}
