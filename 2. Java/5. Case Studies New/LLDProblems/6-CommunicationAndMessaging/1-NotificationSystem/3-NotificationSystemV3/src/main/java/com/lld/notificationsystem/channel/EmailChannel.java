package com.lld.notificationsystem.channel;

import com.lld.notificationsystem.entities.Notification;

public class EmailChannel implements NotificationChannel {
    @Override
    public boolean send(Notification notification) {
        System.out.println("    [Email] Sent to " + notification.getUserId() + ": " + notification.getMessage());
        return true;
    }
}
