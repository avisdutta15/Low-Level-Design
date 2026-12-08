package com.lld.notificationsystem.service;

import com.lld.notificationsystem.dispatcher.NotificationDispatcher;
import com.lld.notificationsystem.entities.Notification;

public class NotificationService {
    private final NotificationDispatcher dispatcher;

    public NotificationService(NotificationDispatcher dispatcher) {
        this.dispatcher = dispatcher;
    }

    public void sendNotification(Notification notification) {
        dispatcher.dispatch(notification);
    }
}
