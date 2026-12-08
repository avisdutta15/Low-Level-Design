package com.lld.socialnetwork.entities;

import java.time.LocalDateTime;
import java.util.UUID;

public class Comment {
    private final String id;
    private final User author;
    private final String content;
    private final LocalDateTime timestamp;

    public Comment(User author, String content) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.author = author;
        this.content = content;
        this.timestamp = LocalDateTime.now();
    }

    public String getId() { return id; }
    public User getAuthor() { return author; }
    public String getContent() { return content; }
    public LocalDateTime getTimestamp() { return timestamp; }
}
