package com.lld.notificationsystem.channel;

import com.lld.notificationsystem.entities.Notification;

// A channel that simulates intermittent failure for demo
public class FlakyEmailChannel implements NotificationChannel {
    private int attempts = 0;

    @Override
    public boolean send(Notification notification) {
        attempts++;
        if (attempts < 3) {
            System.out.println("    [Email] FAILED attempt " + attempts + " for " + notification.getUserId());
            return false;
        }
        System.out.println("    [Email] Sent to " + notification.getUserId() + ": " + notification.getMessage()
                + " (attempt " + attempts + ")");
        attempts = 0; // reset for next notification
        return true;
    }
}
