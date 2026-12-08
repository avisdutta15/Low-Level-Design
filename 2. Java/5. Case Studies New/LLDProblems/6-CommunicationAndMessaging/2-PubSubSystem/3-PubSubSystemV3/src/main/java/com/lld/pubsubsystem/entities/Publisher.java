package com.lld.pubsubsystem.entities;

import java.time.LocalDateTime;

// V3 Publisher creates Message internally (like the C# version).
public class Publisher {

    private final MessageBroker broker;

    public Publisher(MessageBroker broker) {
        this.broker = broker;
    }

    public void publish(String topicName, String payload) {
        broker.publish(topicName, new Message(topicName, payload, LocalDateTime.now()));
    }
}
