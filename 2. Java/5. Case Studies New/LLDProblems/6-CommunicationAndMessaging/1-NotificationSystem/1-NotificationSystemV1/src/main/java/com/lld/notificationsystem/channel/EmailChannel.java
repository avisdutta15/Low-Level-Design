package com.lld.notificationsystem.channel;

import com.lld.notificationsystem.entities.Notification;

public class EmailChannel implements NotificationChannel {
    @Override
    public boolean send(Notification notification) {
        System.out.println("    Sending EMAIL to user " + notification.getUserId() + ": " + notification.getMessage());
        return true;
    }
}
