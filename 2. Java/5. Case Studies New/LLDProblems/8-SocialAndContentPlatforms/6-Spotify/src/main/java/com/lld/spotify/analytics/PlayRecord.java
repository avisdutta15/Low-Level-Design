package com.lld.spotify.analytics;

import java.time.LocalDateTime;

public class PlayRecord {
    private final String userId;
    private final String songId;
    private final LocalDateTime timestamp;

    public PlayRecord(String userId, String songId) {
        this.userId = userId;
        this.songId = songId;
        this.timestamp = LocalDateTime.now();
    }

    // Constructor with explicit timestamp -- for testing
    public PlayRecord(String userId, String songId, LocalDateTime timestamp) {
        this.userId = userId;
        this.songId = songId;
        this.timestamp = timestamp;
    }

    public String getUserId() { return userId; }
    public String getSongId() { return songId; }
    public LocalDateTime getTimestamp() { return timestamp; }
}
