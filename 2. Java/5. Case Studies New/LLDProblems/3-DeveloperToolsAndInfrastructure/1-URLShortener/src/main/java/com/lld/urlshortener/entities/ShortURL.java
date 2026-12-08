package com.lld.urlshortener.entities;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;

public class ShortURL {
    private final String code;
    private final String longUrl;
    private final String userId;
    private final LocalDateTime createdAt;
    private final LocalDateTime expiresAt; // nullable = no expiry
    private final AtomicInteger clickCount = new AtomicInteger(0);

    public ShortURL(String code, String longUrl, String userId, LocalDateTime expiresAt) {
        this.code = code;
        this.longUrl = longUrl;
        this.userId = userId;
        this.createdAt = LocalDateTime.now();
        this.expiresAt = expiresAt;
    }

    public boolean isExpired() {
        return expiresAt != null && LocalDateTime.now().isAfter(expiresAt);
    }

    public int incrementClicks() { return clickCount.incrementAndGet(); }

    public String getCode() { return code; }
    public String getLongUrl() { return longUrl; }
    public String getUserId() { return userId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public int getClickCount() { return clickCount.get(); }
}
