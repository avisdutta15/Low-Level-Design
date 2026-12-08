package com.lld.pubsubsystem.entities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Topic is now an append-only log. No subscriber references here.
// Subscribers read at their own offset via the broker.
public class Topic {

    private final String name;
    private final List<Message> log = new ArrayList<>();
    private final Object lock = new Object();

    public Topic(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void append(Message message) {
        synchronized (lock) {
            log.add(message);
        }
    }

    // Returns messages from offset onward and the new offset.
    public ReadResult read(int offset) {
        synchronized (lock) {
            List<Message> slice = new ArrayList<>(log.subList(offset, log.size()));
            int newOffset = offset + slice.size();
            return new ReadResult(Collections.unmodifiableList(slice), newOffset);
        }
    }

    // Simple holder for the read result (replaces C# tuple)
    public static class ReadResult {
        private final List<Message> messages;
        private final int newOffset;

        public ReadResult(List<Message> messages, int newOffset) {
            this.messages = messages;
            this.newOffset = newOffset;
        }

        public List<Message> getMessages() {
            return messages;
        }

        public int getNewOffset() {
            return newOffset;
        }
    }
}
