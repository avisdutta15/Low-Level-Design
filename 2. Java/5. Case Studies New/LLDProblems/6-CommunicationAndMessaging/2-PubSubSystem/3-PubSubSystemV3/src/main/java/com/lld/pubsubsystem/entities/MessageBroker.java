package com.lld.pubsubsystem.entities;

import com.lld.pubsubsystem.subscriber.Subscriber;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

// V3: Adds filtering, ACK/retry, Replay/Seek on top of V2's pull model.
public class MessageBroker {

    private final ConcurrentHashMap<String, Topic> topics = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Subscriber, ConcurrentHashMap<String, Integer>> offsets = new ConcurrentHashMap<>();

    private static final int MAX_RETRIES = 3;

    // ---- Singleton (static holder idiom) ----
    private MessageBroker() { }

    private static class Holder {
        private static final MessageBroker INSTANCE = new MessageBroker();
    }

    public static MessageBroker getInstance() {
        return Holder.INSTANCE;
    }

    // ---- Topic management ----

    public void addTopic(String topicName) {
        topics.putIfAbsent(topicName, new Topic(topicName));
    }

    public Topic getTopic(String topicName) {
        Topic topic = topics.get(topicName);
        if (topic == null) {
            throw new IllegalArgumentException("Topic '" + topicName + "' not found");
        }
        return topic;
    }

    // ---- Subscribe / Unsubscribe ----

    public void subscribe(String topicName, Subscriber subscriber) {
        getTopic(topicName); // validate
        ConcurrentHashMap<String, Integer> topicOffsets =
                offsets.computeIfAbsent(subscriber, k -> new ConcurrentHashMap<>());
        topicOffsets.putIfAbsent(topicName, 0);
    }

    public void unsubscribe(String topicName, Subscriber subscriber) {
        ConcurrentHashMap<String, Integer> topicOffsets = offsets.get(subscriber);
        if (topicOffsets != null) {
            topicOffsets.remove(topicName);
        }
    }

    // ---- Publish ----

    public void publish(String topicName, Message message) {
        getTopic(topicName).append(message);
    }

    // ---- Poll with filtering + ACK/Retry ----

    public void poll(String topicName, Subscriber subscriber) {
        Topic topic = getTopic(topicName);

        ConcurrentHashMap<String, Integer> topicOffsets = offsets.get(subscriber);
        if (topicOffsets == null || !topicOffsets.containsKey(topicName)) {
            throw new IllegalStateException(subscriber + " not subscribed to '" + topicName + "'");
        }

        int offset = topicOffsets.get(topicName);
        Topic.ReadResult result = topic.read(offset);

        // Apply filter
        List<Message> filtered;
        if (subscriber.getFilter() != null) {
            filtered = result.getMessages().stream()
                    .filter(m -> subscriber.getFilter().matches(m))
                    .collect(Collectors.toList());
        } else {
            filtered = List.copyOf(result.getMessages());
        }

        if (filtered.isEmpty()) {
            // Still advance offset past unfiltered messages
            topicOffsets.put(topicName, result.getNewOffset());
            System.out.println("  [" + subscriber + "] no new messages on '" + topicName + "'");
            return;
        }

        // Deliver with retry
        boolean acked = false;
        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            acked = subscriber.onMessages(filtered);
            if (acked) {
                break;
            }
            System.out.println("  [" + subscriber + "] retry " + attempt + "/" + MAX_RETRIES + " for '" + topicName + "'");
        }

        if (acked) {
            topicOffsets.put(topicName, result.getNewOffset()); // advance only on ACK
        } else {
            System.out.println("  [" + subscriber + "] DROPPED after " + MAX_RETRIES + " retries on '" + topicName + "'");
        }
    }

    // ---- Replay: reset offset to 0 ----

    public void replay(String topicName, Subscriber subscriber) {
        ConcurrentHashMap<String, Integer> topicOffsets = offsets.get(subscriber);
        if (topicOffsets != null) {
            topicOffsets.put(topicName, 0);
        }
    }

    // ---- Seek to specific offset ----

    public void seek(String topicName, Subscriber subscriber, int offset) {
        ConcurrentHashMap<String, Integer> topicOffsets = offsets.get(subscriber);
        if (topicOffsets != null) {
            topicOffsets.put(topicName, offset);
        }
    }
}
