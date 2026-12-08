package com.lld.notificationsystem.channel;

import com.lld.notificationsystem.entities.Notification;

// Simulates a channel that fails the first N-1 attempts
public class FlakyChannel implements NotificationChannel {
    private final String name;
    private int attempts;
    private final int failUntilAttempt;

    public FlakyChannel(String name, int failUntilAttempt) {
        this.name = name;
        this.failUntilAttempt = failUntilAttempt;
    }

    @Override
    public boolean send(Notification notification) {
        attempts++;
        if (attempts < failUntilAttempt) {
            System.out.println("    [" + name + "] FAILED attempt " + attempts);
            return false;
        }
        System.out.println("    [" + name + "] Sent to " + notification.getUserId()
                + ": " + notification.getMessage() + " (attempt " + attempts + ")");
        attempts = 0;
        return true;
    }
}
