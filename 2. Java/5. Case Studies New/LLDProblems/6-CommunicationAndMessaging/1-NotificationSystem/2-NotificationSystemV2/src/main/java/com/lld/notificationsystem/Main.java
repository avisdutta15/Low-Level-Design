package com.lld.notificationsystem;

import com.lld.notificationsystem.channel.FlakyChannel;
import com.lld.notificationsystem.channel.NotificationChannel;
import com.lld.notificationsystem.dispatcher.NotificationDispatcher;
import com.lld.notificationsystem.entities.Notification;
import com.lld.notificationsystem.enums.ChannelType;
import com.lld.notificationsystem.preference.UserPreference;
import com.lld.notificationsystem.preference.UserPreferenceService;
import com.lld.notificationsystem.retry.ExponentialBackoffRetryPolicy;
import com.lld.notificationsystem.retry.NoRetryPolicy;
import com.lld.notificationsystem.retry.RetryPolicy;
import com.lld.notificationsystem.retry.SimpleRetryPolicy;
import com.lld.notificationsystem.service.NotificationService;

import java.util.EnumSet;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        UserPreferenceService preferenceService = new UserPreferenceService();

        preferenceService.savePreference(
                new UserPreference("user123", EnumSet.of(ChannelType.EMAIL, ChannelType.SMS, ChannelType.PUSH)));

        // Different retry policy per channel:
        //   Email -- Exponential Backoff (transient server failures)
        //   SMS   -- Simple Retry 3x (fast network, just try again)
        //   Push  -- No Retry (real-time, stale pushes are useless)
        Map<ChannelType, RetryPolicy> retryPolicies = Map.of(
                ChannelType.EMAIL, new ExponentialBackoffRetryPolicy(4, 50),
                ChannelType.SMS, new SimpleRetryPolicy(3),
                ChannelType.PUSH, new NoRetryPolicy()
        );

        // -- Demo 1: All channels succeed (retry not triggered) --
        System.out.println("=== All channels succeed ===");
        NotificationDispatcher dispatcher = new NotificationDispatcher(preferenceService, retryPolicies);
        NotificationService service = new NotificationService(dispatcher);
        service.sendNotification(new Notification("user123", "Your order shipped!"));

        // -- Demo 2: Flaky Email with Exponential Backoff --
        System.out.println("\n=== Flaky Email (Exponential Backoff) ===");
        NotificationDispatcher flakyEmailDispatcher = new NotificationDispatcher(preferenceService, retryPolicies,
                Map.of(ChannelType.EMAIL, new FlakyChannel("Email", 3)));
        new NotificationService(flakyEmailDispatcher)
                .sendNotification(new Notification("user123", "Payment received"));

        // -- Demo 3: Flaky SMS with Simple Retry --
        System.out.println("\n=== Flaky SMS (Simple Retry) ===");
        NotificationDispatcher flakySmsDispatcher = new NotificationDispatcher(preferenceService, retryPolicies,
                Map.of(ChannelType.SMS, new FlakyChannel("SMS", 2)));
        new NotificationService(flakySmsDispatcher)
                .sendNotification(new Notification("user123", "OTP: 482913"));

        // -- Demo 4: Flaky Push with No Retry (fails immediately) --
        System.out.println("\n=== Flaky Push (No Retry -- drops immediately) ===");
        NotificationDispatcher flakyPushDispatcher = new NotificationDispatcher(preferenceService, retryPolicies,
                Map.of(ChannelType.PUSH, new FlakyChannel("Push", 3)));
        new NotificationService(flakyPushDispatcher)
                .sendNotification(new Notification("user123", "New message from Alice"));
    }
}
