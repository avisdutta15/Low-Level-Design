package com.lld.moviebookingsystem.entities;

import com.lld.moviebookingsystem.enums.BookingStatus;
import com.lld.moviebookingsystem.enums.SeatStatus;
import com.lld.moviebookingsystem.payment.*;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

public class BookingService {
    private final ConcurrentHashMap<String, Movie> movies = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Theater> theaters = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Show> shows = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Booking> bookings = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, User> users = new ConcurrentHashMap<>();
    private final ScheduledExecutorService lockCleanup;
    private static final Duration LOCK_TTL = Duration.ofMinutes(5);

    public BookingService() {
        this.lockCleanup = Executors.newScheduledThreadPool(1);
        // Cleanup expired locks every 30 seconds
        lockCleanup.scheduleAtFixedRate(this::cleanupExpiredLocks, 30, 30, TimeUnit.SECONDS);
    }

    //  Setup 
    public void addMovie(Movie m) { movies.put(m.getId(), m); }
    public void addTheater(Theater t) { theaters.put(t.getId(), t); }
    public void addShow(Show s) { shows.put(s.getId(), s); }
    public void addUser(User u) { users.put(u.getId(), u); }

    //  Browse available seats 
    public List<ShowSeat> getAvailableSeats(String showId) {
        return getShow(showId).getAvailableSeats();
    }

    //  Lock seats (with TTL and rollback) 
    public boolean lockSeats(String userId, String showId, List<String> seatIds) {
        Show show = getShow(showId);
        List<String> locked = new ArrayList<>();

        for (String seatId : seatIds) {
            ShowSeat seat = show.getSeat(seatId);
            if (seat == null) {
                rollbackLocks(userId, show, locked);
                throw new RuntimeException("Seat not found: " + seatId);
            }
            if (seat.tryLock(userId, LOCK_TTL)) {
                locked.add(seatId);
                System.out.println("[Lock] " + userId + " locked " + seatId +
                        " (expires in " + LOCK_TTL.toMinutes() + " min)");
            } else {
                // Failed -- rollback all previously locked
                rollbackLocks(userId, show, locked);
                System.out.println("[Lock FAILED] " + seatId + " not available for " + userId);
                return false;
            }
        }
        return true;
    }

    //  Confirm booking (lock > booked) 
    public Booking confirmBooking(String userId, String showId, List<String> seatIds, PaymentModeStrategy paymentMode) {
        Show show = getShow(showId);

        // Verify all seats are locked by this user and not expired
        double total = 0;
        for (String seatId : seatIds) {
            ShowSeat seat = show.getSeat(seatId);
            if (seat == null) throw new RuntimeException("Seat not found: " + seatId);
            if (!seat.isLockedBy(userId))
                throw new RuntimeException("Seat " + seatId + " not locked by " + userId + " (expired or not locked)");
            total += seat.getPrice();
        }

        // Process payment
        PaymentResult result = paymentMode.pay(total);
        if (!result.isSuccess()) {
            // Payment failed -- release locks
            for (String seatId : seatIds) show.getSeat(seatId).unlock(userId);
            throw new RuntimeException("Payment failed: " + result.getMessage());
        }

        // Confirm all seats
        for (String seatId : seatIds) {
            ShowSeat seat = show.getSeat(seatId);
            if (!seat.confirm(userId)) {
                // Lock expired between payment and confirm -- very rare edge case
                throw new RuntimeException("Lock expired for " + seatId + " during confirmation");
            }
        }

        Booking booking = new Booking(userId, showId, seatIds, total);
        bookings.put(booking.getId(), booking);
        System.out.println("[Booked] " + userId + " booked " + seatIds + " for ₹" + String.format("%.2f", total));
        return booking;
    }

    //  Cancel lock (user changes mind before paying) 
    public void cancelLock(String userId, String showId, List<String> seatIds) {
        Show show = getShow(showId);
        for (String seatId : seatIds) {
            ShowSeat seat = show.getSeat(seatId);
            if (seat != null) seat.unlock(userId);
        }
        System.out.println("[Unlock] " + userId + " released seats " + seatIds);
    }

    //  Cancel booking 
    public void cancelBooking(String bookingId) {
        Booking booking = bookings.get(bookingId);
        if (booking == null) throw new RuntimeException("Booking not found: " + bookingId);
        Show show = getShow(booking.getShowId());

        for (String seatId : booking.getSeatIds()) {
            ShowSeat seat = show.getSeat(seatId);
            if (seat != null) {
                // Reset seat -- force available (it was BOOKED, not locked)
                seat.unlock(booking.getUserId());
            }
        }
        booking.setStatus(BookingStatus.CANCELLED);
        System.out.println("[Cancelled] Booking " + bookingId);
    }

    //  Cleanup expired locks 
    private void cleanupExpiredLocks() {
        int released = 0;
        for (Show show : shows.values()) {
            for (ShowSeat seat : show.getSeatMap().values()) {
                if (seat.releaseIfExpired()) released++;
            }
        }
        if (released > 0) System.out.println("[Cleanup] Released " + released + " expired lock(s)");
    }

    private void rollbackLocks(String userId, Show show, List<String> lockedIds) {
        for (String id : lockedIds) {
            show.getSeat(id).unlock(userId);
        }
    }

    private Show getShow(String id) {
        Show s = shows.get(id);
        if (s == null) throw new RuntimeException("Show not found: " + id);
        return s;
    }

    public void shutdown() { lockCleanup.shutdownNow(); }
}
