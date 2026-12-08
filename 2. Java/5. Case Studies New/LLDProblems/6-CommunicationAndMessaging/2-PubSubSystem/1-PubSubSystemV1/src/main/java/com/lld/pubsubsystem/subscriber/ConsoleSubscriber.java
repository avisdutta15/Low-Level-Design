package com.lld.pubsubsystem.subscriber;

import com.lld.pubsubsystem.entities.Message;

public class ConsoleSubscriber extends Subscriber {

    private final String name;

    public ConsoleSubscriber(String name) {
        this.name = name;
    }

    @Override
    public void onMessage(Message message) {
        System.out.println("[" + name + "] received : [" + message.getPayload() + "]");
    }

    @Override
    public String toString() {
        return name;
    }
}
