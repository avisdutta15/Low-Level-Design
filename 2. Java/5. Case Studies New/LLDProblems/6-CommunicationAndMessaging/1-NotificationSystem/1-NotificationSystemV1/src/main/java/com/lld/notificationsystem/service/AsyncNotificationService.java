package com.lld.notificationsystem.service;

import com.lld.notificationsystem.dispatcher.NotificationDispatcher;
import com.lld.notificationsystem.entities.Notification;

import java.util.concurrent.CompletableFuture;

public class AsyncNotificationService {
    private final NotificationDispatcher dispatcher;

    public AsyncNotificationService(NotificationDispatcher dispatcher) {
        this.dispatcher = dispatcher;
    }

    public CompletableFuture<Void> sendNotification(Notification notification) {
        return CompletableFuture.runAsync(() -> dispatcher.dispatch(notification));
    }
}
