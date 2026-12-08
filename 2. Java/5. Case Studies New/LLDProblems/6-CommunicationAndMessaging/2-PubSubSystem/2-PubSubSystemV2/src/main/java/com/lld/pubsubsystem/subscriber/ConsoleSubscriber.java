package com.lld.pubsubsystem.subscriber;

import com.lld.pubsubsystem.entities.Message;

import java.util.List;

public class ConsoleSubscriber extends Subscriber {

    private final String name;

    public ConsoleSubscriber(String name) {
        this.name = name;
    }

    @Override
    public void onMessages(List<Message> messages) {
        for (Message msg : messages) {
            System.out.println("[" + name + "] received: " + msg);
        }
    }

    @Override
    public String toString() {
        return name;
    }
}
