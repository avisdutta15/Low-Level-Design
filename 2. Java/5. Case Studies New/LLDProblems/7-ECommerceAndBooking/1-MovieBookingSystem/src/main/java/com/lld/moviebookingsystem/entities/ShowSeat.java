package com.lld.moviebookingsystem.entities;

import com.lld.moviebookingsystem.enums.SeatStatus;
import com.lld.moviebookingsystem.enums.SeatType;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicReference;

public class ShowSeat {
    private final String seatId;
    private final SeatType type;
    private final double price;
    private final AtomicReference<SeatLock> lock = new AtomicReference<>(null);
    private volatile SeatStatus status = SeatStatus.AVAILABLE;

    public ShowSeat(String seatId, SeatType type, double price) {
        this.seatId = seatId;
        this.type = type;
        this.price = price;
    }

    // CAS lock -- only one user can lock a seat
    public boolean tryLock(String userId, Duration ttl) {
        SeatLock newLock = new SeatLock(userId, LocalDateTime.now().plus(ttl));
        if (lock.compareAndSet(null, newLock)) {
            status = SeatStatus.LOCKED;
            return true;
        }
        // Check if existing lock is expired -- try to take over
        SeatLock current = lock.get();
        if (current != null && current.isExpired()) {
            if (lock.compareAndSet(current, newLock)) {
                status = SeatStatus.LOCKED;
                return true;
            }
        }
        return false;
    }

    // Release -- only the holder can unlock
    public boolean unlock(String userId) {
        SeatLock current = lock.get();
        if (current != null && current.getUserId().equals(userId)) {
            if (lock.compareAndSet(current, null)) {
                status = SeatStatus.AVAILABLE;
                return true;
            }
        }
        return false;
    }

    // Confirm -- lock holder converts to permanent booking
    public boolean confirm(String userId) {
        SeatLock current = lock.get();
        if (current != null && current.getUserId().equals(userId) && !current.isExpired()) {
            status = SeatStatus.BOOKED;
            return true;
        }
        return false;
    }

    // Cleanup -- release if expired
    public boolean releaseIfExpired() {
        SeatLock current = lock.get();
        if (current != null && current.isExpired() && status == SeatStatus.LOCKED) {
            if (lock.compareAndSet(current, null)) {
                status = SeatStatus.AVAILABLE;
                return true;
            }
        }
        return false;
    }

    public boolean isAvailable() {
        return status == SeatStatus.AVAILABLE && lock.get() == null;
    }

    public boolean isLockedBy(String userId) {
        SeatLock current = lock.get();
        return current != null && current.getUserId().equals(userId) && !current.isExpired();
    }

    public String getSeatId() { return seatId; }
    public SeatType getType() { return type; }
    public double getPrice() { return price; }
    public SeatStatus getStatus() { return status; }
}
