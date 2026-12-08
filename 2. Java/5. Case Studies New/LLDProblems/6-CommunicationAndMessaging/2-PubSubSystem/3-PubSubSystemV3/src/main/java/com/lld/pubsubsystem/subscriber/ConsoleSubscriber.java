package com.lld.pubsubsystem.subscriber;

import com.lld.pubsubsystem.entities.Message;

import java.util.List;

public class ConsoleSubscriber extends Subscriber {

    private final boolean simulateFailure;
    private int callCount;

    public ConsoleSubscriber(String name) {
        this(name, false);
    }

    public ConsoleSubscriber(String name, boolean simulateFailure) {
        super(name);
        this.simulateFailure = simulateFailure;
    }

    @Override
    public boolean onMessages(List<Message> messages) {
        callCount++;
        if (simulateFailure && callCount == 1) {
            System.out.println("  [" + getName() + "] FAILED to process (will retry)");
            return false;
        }
        for (Message msg : messages) {
            System.out.println("  [" + getName() + "] received: " + msg);
        }
        return true;
    }
}
