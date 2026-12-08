package com.lld.pubsubsystem.entities;

import com.lld.pubsubsystem.subscriber.Subscriber;

import java.util.concurrent.ConcurrentHashMap;

// V2: Pull-based broker with per-subscriber offset tracking.
// _offsets[subscriber][topicName] = int offset
public class MessageBroker {

    private final ConcurrentHashMap<String, Topic> topics = new ConcurrentHashMap<>();

    // Two-level map: subscriber -> topic -> current read offset
    private final ConcurrentHashMap<Subscriber, ConcurrentHashMap<String, Integer>> offsets = new ConcurrentHashMap<>();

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
        getTopic(topicName); // validate topic exists
        offsets.computeIfAbsent(subscriber, k -> {
            ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();
            map.put(topicName, 0);
            return map;
        });
        // If subscriber already exists but topic is new for them
        offsets.get(subscriber).putIfAbsent(topicName, 0);
    }

    public void unsubscribe(String topicName, Subscriber subscriber) {
        ConcurrentHashMap<String, Integer> topicOffsets = offsets.get(subscriber);
        if (topicOffsets != null) {
            topicOffsets.remove(topicName);
        }
        offsets.remove(subscriber);
    }

    // ---- Publish: just append to the topic log ----

    public void publish(String topicName, Message message) {
        getTopic(topicName).append(message);
    }

    // ---- Poll: subscriber pulls messages at their own pace ----

    public void poll(String topicName, Subscriber subscriber) {
        Topic topic = getTopic(topicName);

        ConcurrentHashMap<String, Integer> topicOffsets = offsets.get(subscriber);
        if (topicOffsets == null || !topicOffsets.containsKey(topicName)) {
            throw new IllegalStateException(subscriber + " is not subscribed to '" + topicName + "'");
        }

        int offset = topicOffsets.get(topicName);
        Topic.ReadResult result = topic.read(offset);
        topicOffsets.put(topicName, result.getNewOffset());

        if (!result.getMessages().isEmpty()) {
            subscriber.onMessages(result.getMessages());
        } else {
            System.out.println("[" + subscriber + "] no new messages on '" + topicName + "' (at offset " + offset + ")");
        }
    }
}
