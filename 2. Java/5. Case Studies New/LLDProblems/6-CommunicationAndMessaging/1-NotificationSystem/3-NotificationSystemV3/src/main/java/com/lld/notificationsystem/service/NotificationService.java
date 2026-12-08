package com.lld.notificationsystem.service;

import com.lld.notificationsystem.dispatcher.NotificationDispatcher;
import com.lld.notificationsystem.entities.Notification;
import com.lld.notificationsystem.template.NotificationTemplate;

import java.util.Map;

public class NotificationService {
    private final NotificationDispatcher dispatcher;

    public NotificationService(NotificationDispatcher dispatcher) {
        this.dispatcher = dispatcher;
    }

    // Send with a raw message
    public void sendNotification(Notification notification) {
        dispatcher.dispatch(notification);
    }

    // Send with a template + context (resolves placeholders before dispatch)
    public void sendNotification(String userId, NotificationTemplate template, Map<String, String> context) {
        String resolvedMessage = template.render(context);
        System.out.println("  -- Resolved: \"" + resolvedMessage + "\"");
        dispatcher.dispatch(new Notification(userId, resolvedMessage));
    }
}
