package com.lld.notificationsystem;

import com.lld.notificationsystem.channel.FlakyEmailChannel;
import com.lld.notificationsystem.channel.NotificationChannel;
import com.lld.notificationsystem.dispatcher.NotificationDispatcher;
import com.lld.notificationsystem.entities.Notification;
import com.lld.notificationsystem.enums.ChannelType;
import com.lld.notificationsystem.preference.UserPreference;
import com.lld.notificationsystem.preference.UserPreferenceService;
import com.lld.notificationsystem.service.AsyncNotificationService;
import com.lld.notificationsystem.service.NotificationService;

import java.util.EnumSet;
import java.util.Map;

public class Main {
    public static void main(String[] args) throws Exception {
        // Defining preference service
        UserPreferenceService preferenceService = new UserPreferenceService();

        // Defining user preference with Email and SMS as preferred channels
        preferenceService.savePreference(
                new UserPreference("user123", EnumSet.of(ChannelType.EMAIL, ChannelType.SMS)));

        // Defining notification dispatcher (with retry, maxRetries=3)
        NotificationDispatcher dispatcher = new NotificationDispatcher(preferenceService, 3);

        // Defining async service
        AsyncNotificationService asyncService = new AsyncNotificationService(dispatcher);

        // Defining synchronous service
        NotificationService service = new NotificationService(dispatcher);

        // Defining notification to send through multiple channels
        Notification notification = new Notification("user123", "Your order has been shipped!");

        // Sending notification through synchronous service
        System.out.println("=== Synchronous Send ===");
        service.sendNotification(notification);

        // Sending notification through asynchronous service
        System.out.println("\n=== Asynchronous Send ===");
        asyncService.sendNotification(notification).get();

        // Demo: Retry with a flaky email channel
        System.out.println("\n=== Retry Demo (Flaky Email) ===");
        preferenceService.savePreference(
                new UserPreference("user456", EnumSet.of(ChannelType.EMAIL)));

        // Override factory with flaky channel
        NotificationDispatcher flakyDispatcher = new NotificationDispatcher(preferenceService, 3,
                Map.of(ChannelType.EMAIL, new FlakyEmailChannel()));

        NotificationService flakyService = new NotificationService(flakyDispatcher);
        flakyService.sendNotification(new Notification("user456", "Important security alert!"));
    }
}
