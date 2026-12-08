package com.lld.notificationsystem.channel;

import com.lld.notificationsystem.entities.Notification;

public interface NotificationChannel {
    // Returns true if sent successfully, false on failure
    boolean send(Notification notification);
}
