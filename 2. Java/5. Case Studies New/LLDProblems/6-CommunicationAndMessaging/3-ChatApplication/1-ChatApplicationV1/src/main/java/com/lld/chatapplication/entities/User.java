package com.lld.chatapplication.entities;

// Represents a participant in the chat system.
// Each user has a unique Id and a display Name.
// The onMessageReceived callback simulates real-time delivery --
// in a real system this would push to a WebSocket/SSE connection.
public class User {

    private final String id;
    private final String name;

    public User(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public String getId() { return id; }
    public String getName() { return name; }

    // Called by Chat.sendMessage() to notify this user of a new message.
    // Skips if the user is the sender (no need to echo your own message).
    // In production, this would push to the user's active connection.
    public void onMessageReceived(String chatId, Message message) {
        if (!message.getSenderId().equals(id)) { // Don't notify sender of their own message
            System.out.printf("    [%s] received in %s: %s (from %s)%n",
                    name, chatId, message.getContent(), message.getSenderId());
        }
    }

    @Override
    public String toString() { return name; }
}
