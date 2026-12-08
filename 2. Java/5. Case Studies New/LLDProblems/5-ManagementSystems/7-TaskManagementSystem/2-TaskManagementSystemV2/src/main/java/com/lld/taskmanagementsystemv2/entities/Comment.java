package com.lld.taskmanagementsystemv2.entities;

import java.time.LocalDateTime;
import java.util.UUID;

// A comment left by a user on a task.
// Immutable after creation.
public class Comment {
    private final String id;
    private final String content;
    private final User author;
    private final LocalDateTime timestamp;

    public Comment(User author, String content) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.author = author;
        this.content = content;
        this.timestamp = LocalDateTime.now();
    }

    public String getId() { return id; }
    public String getContent() { return content; }
    public User getAuthor() { return author; }
    public LocalDateTime getTimestamp() { return timestamp; }

    @Override
    public String toString() {
        return author.getName() + ": \"" + content + "\"";
    }
}
