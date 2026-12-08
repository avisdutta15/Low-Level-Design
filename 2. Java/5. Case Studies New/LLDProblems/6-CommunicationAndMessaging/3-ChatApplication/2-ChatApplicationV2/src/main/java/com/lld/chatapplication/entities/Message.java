package com.lld.chatapplication.entities;

import java.time.LocalDateTime;
import java.util.UUID;

// Message is the fundamental data unit of the chat system.
// It is immutable -- once created, its state never changes.
// This guarantees thread-safety and satisfies the "no edit/delete" requirement.
public class Message {

    private final String id;
    private final String senderId;
    private final String content;
    private final LocalDateTime timestamp;

    public Message(String senderId, String content) {
        this.id = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        this.senderId = senderId;
        this.content = content;
        this.timestamp = LocalDateTime.now();
    }

    public String getId() { return id; }
    public String getSenderId() { return senderId; }
    public String getContent() { return content; }
    public LocalDateTime getTimestamp() { return timestamp; }

    @Override
    public String toString() {
        return String.format("[%s] %s: %s",
                timestamp.toLocalTime().withNano(0), senderId, content);
    }
}
