package com.lld.pubsubsystem.entities;

import com.lld.pubsubsystem.subscriber.Subscriber;

import java.util.concurrent.ConcurrentHashMap;

// Singleton broker. ConcurrentHashMap replaces C# ImmutableDictionary + ImmutableInterlocked.
public class MessageBroker {

    private final ConcurrentHashMap<String, Topic> topics = new ConcurrentHashMap<>();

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

    // ---- Subscribe / Publish ----

    public void subscribe(String topicName, Subscriber subscriber) {
        getTopic(topicName).subscribe(subscriber);
    }

    public void publish(String topicName, Message message) {
        getTopic(topicName).publish(message);
    }
}
