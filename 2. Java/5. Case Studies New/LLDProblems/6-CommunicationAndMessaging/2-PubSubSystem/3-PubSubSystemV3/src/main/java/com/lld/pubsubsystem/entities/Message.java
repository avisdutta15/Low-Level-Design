package com.lld.pubsubsystem.entities;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

// V3: Message now has a short Id for tracing.
public class Message {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final String id;
    private final String topicName;
    private final String payload;
    private final LocalDateTime timeStamp;

    public Message(String topicName, String payload, LocalDateTime timeStamp) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.topicName = topicName;
        this.payload = payload;
        this.timeStamp = timeStamp;
    }

    public String getId() {
        return id;
    }

    public String getTopicName() {
        return topicName;
    }

    public String getPayload() {
        return payload;
    }

    public LocalDateTime getTimeStamp() {
        return timeStamp;
    }

    @Override
    public String toString() {
        return "[" + timeStamp.format(FORMATTER) + "] " + topicName + ": " + payload + " (id:" + id + ")";
    }
}
