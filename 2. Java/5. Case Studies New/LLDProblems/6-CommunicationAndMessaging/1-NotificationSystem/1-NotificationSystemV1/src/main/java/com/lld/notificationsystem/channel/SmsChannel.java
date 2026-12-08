package com.lld.notificationsystem.channel;

import com.lld.notificationsystem.entities.Notification;

public class SmsChannel implements NotificationChannel {
    @Override
    public boolean send(Notification notification) {
        System.out.println("    Sending SMS to user " + notification.getUserId() + ": " + notification.getMessage());
        return true;
    }
}
