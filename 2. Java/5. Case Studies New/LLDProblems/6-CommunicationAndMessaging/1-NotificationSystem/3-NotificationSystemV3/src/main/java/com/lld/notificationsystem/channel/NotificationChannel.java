package com.lld.notificationsystem.channel;

import com.lld.notificationsystem.entities.Notification;

public interface NotificationChannel {
    boolean send(Notification notification);
}
