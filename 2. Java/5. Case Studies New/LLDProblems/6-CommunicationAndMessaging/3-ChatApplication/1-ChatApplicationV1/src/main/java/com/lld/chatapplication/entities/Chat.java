package com.lld.chatapplication.entities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Abstract base class for all chat types (DM, group, future: channels, broadcasts).
// Holds the participant list and the message history.
//
// Key invariants:
//   - history is append-only: messages are never removed or modified
//   - lock (synchronized) ensures ordering: concurrent sends are serialized
//   - sendMessage validates the sender is a participant before proceeding
public abstract class Chat {

    private final String chatId;

    // Participant list -- subclasses manage adding/removing
    protected final List<User> participants = new ArrayList<>();

    // Append-only message log. This is the source of truth for chat history.
    // Only add() is called, never remove() or set().
    private final List<Message> history = new ArrayList<>();

    // Lock object ensures messages are appended in order even under concurrent sends.
    // Without this, two simultaneous sendMessage calls could interleave.
    private final Object lock = new Object();

    protected Chat(String chatId) {
        this.chatId = chatId;
    }

    public String getChatId() { return chatId; }

    // Expose participants as read-only to prevent external modification
    public List<User> getParticipants() {
        return Collections.unmodifiableList(participants);
    }

    // Returns a snapshot copy of the history.
    // Callers get a frozen view -- subsequent messages won't appear in the returned list.
    // This is thread-safe: we copy under lock.
    public List<Message> getHistory() {
        synchronized (lock) {
            return Collections.unmodifiableList(new ArrayList<>(history));
        }
    }

    // Core operation: create message -> append to history -> deliver to participants
    public void sendMessage(User sender, String content) {
        // 1. Validate: only participants can send messages in this chat
        if (!participants.contains(sender)) {
            throw new IllegalStateException(sender.getName() + " is not a participant in chat " + chatId);
        }

        // 2. Create an immutable message (timestamp is set at creation time)
        Message message = new Message(sender.getId(), content);

        // 3. Append to history under lock -- guarantees ordering
        //    If two threads call sendMessage simultaneously, one will wait.
        //    This ensures history[i].timestamp <= history[i+1].timestamp
        synchronized (lock) {
            history.add(message);
        }

        // 4. Deliver to all participants (real-time notification)
        //    Each participant's onMessageReceived is called synchronously.
        //    The sender's callback will skip (no self-echo).
        for (User participant : participants) {
            participant.onMessageReceived(chatId, message);
        }
    }
}
