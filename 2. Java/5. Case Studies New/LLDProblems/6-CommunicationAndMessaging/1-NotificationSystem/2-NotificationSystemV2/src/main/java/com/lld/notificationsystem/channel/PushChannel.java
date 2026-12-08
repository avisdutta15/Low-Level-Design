package com.lld.notificationsystem.channel;

import com.lld.notificationsystem.entities.Notification;

public class PushChannel implements NotificationChannel {
    @Override
    public boolean send(Notification notification) {
        System.out.println("    [Push] Sent to " + notification.getUserId() + ": " + notification.getMessage());
        return true;
    }
}
