package com.lld.moviebookingsystem.entities;

import java.time.LocalDateTime;

// Immutable -- stored in AtomicReference
public class SeatLock {
    private final String userId;
    private final LocalDateTime expiryTime;

    public SeatLock(String userId, LocalDateTime expiryTime) {
        this.userId = userId;
        this.expiryTime = expiryTime;
    }

    public boolean isExpired() { return LocalDateTime.now().isAfter(expiryTime); }
    public String getUserId() { return userId; }
    public LocalDateTime getExpiryTime() { return expiryTime; }
}
