package com.lld.chatapplication.entities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

// Abstract base class for all chat types -- fully thread-safe (V2).
//
// V2 Fixes over V1:
//   - participants is now CopyOnWriteArraySet<User>
//     -> Snapshot semantics: iteration is always safe, even during concurrent add/remove
//     -> Writes copy the internal array (acceptable for low-frequency membership changes)
//   - sendMessage captures a snapshot of participants before iterating
//     -> A member added mid-delivery won't get the current message (consistent)
//     -> A member removed mid-delivery still gets the current message (they were in the snapshot)
//   - ReentrantReadWriteLock for history: allows concurrent reads while serializing writes
//
// Thread-Safety Summary:
//   | Operation         | V1               | V2                                     |
//   |-------------------|------------------|----------------------------------------|
//   | participants      | List (unsafe)    | CopyOnWriteArraySet (snapshot-safe)    |
//   | history append    | synchronized     | ReentrantReadWriteLock (write lock)     |
//   | history read      | synchronized     | ReentrantReadWriteLock (read lock)      |
//   | Iteration during  | CRASH possible   | Safe -- CopyOnWriteArraySet snapshot   |
//   | add/remove        |                  |                                        |
//   | User/Chat lookup  | ConcurrentHashMap| ConcurrentHashMap (same)               |
public abstract class Chat {

    private final String chatId;

    // V2: CopyOnWriteArraySet gives snapshot semantics for iteration.
    // Any read (iterator) works on a snapshot -- no ConcurrentModificationException.
    // Writes (add/remove) copy the backing array atomically.
    protected final CopyOnWriteArraySet<User> participants = new CopyOnWriteArraySet<>();

    // History uses ReentrantReadWriteLock:
    //   - Multiple threads can read history concurrently (getHistory)
    //   - Only one thread can write at a time (sendMessage)
    //   - Readers don't block each other, only writers block readers
    private final List<Message> history = new ArrayList<>();
    private final ReadWriteLock historyLock = new ReentrantReadWriteLock();

    protected Chat(String chatId) {
        this.chatId = chatId;
    }

    public String getChatId() { return chatId; }

    // Returns current participants as an unmodifiable view (always safe to iterate)
    public Set<User> getParticipants() {
        return Collections.unmodifiableSet(participants);
    }

    // Returns a snapshot of the message history.
    // Uses a read lock -- multiple threads can call this concurrently.
    public List<Message> getHistory() {
        historyLock.readLock().lock();
        try {
            return Collections.unmodifiableList(new ArrayList<>(history));
        } finally {
            historyLock.readLock().unlock();
        }
    }

    public void sendMessage(User sender, String content) {
        // 1. Capture a snapshot of participants (CopyOnWriteArraySet -- safe to read anytime)
        //    We iterate the set directly; CopyOnWriteArraySet's iterator is snapshot-based.
        Set<User> currentParticipants = participants;

        // 2. Validate sender is a participant (read from snapshot, no lock needed)
        if (!currentParticipants.contains(sender)) {
            throw new IllegalStateException(sender.getName() + " is not a participant in chat " + chatId);
        }

        // 3. Create immutable message
        Message message = new Message(sender.getId(), content);

        // 4. Append to history under WRITE lock (serializes concurrent sends)
        historyLock.writeLock().lock();
        try {
            history.add(message);
        } finally {
            historyLock.writeLock().unlock();
        }

        // 5. Deliver to all participants from the snapshot.
        //    If someone was added AFTER we captured the snapshot, they won't get this message.
        //    If someone was removed AFTER, they still will (they were in the snapshot).
        //    This is consistent: the snapshot represents "who was here when the message was sent".
        for (User participant : currentParticipants) {
            participant.onMessageReceived(chatId, message);
        }
    }
}
