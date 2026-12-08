package com.lld.pubsubsystem.entities;

public class Publisher {

    private final MessageBroker broker;

    public Publisher(MessageBroker broker) {
        this.broker = broker;
    }

    public void publish(String topicName, Message message) {
        broker.publish(topicName, message);
    }
}
