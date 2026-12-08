package com.lld.notificationsystem;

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
import com.lld.notificationsystem.template.NotificationTemplate;

import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        UserPreferenceService preferenceService = new UserPreferenceService();

        // Retry policies per channel (same as V2)
        Map<ChannelType, RetryPolicy> retryPolicies = Map.of(
                ChannelType.EMAIL, new ExponentialBackoffRetryPolicy(3, 50),
                ChannelType.SMS, new SimpleRetryPolicy(3),
                ChannelType.PUSH, new NoRetryPolicy()
        );

        NotificationDispatcher dispatcher = new NotificationDispatcher(preferenceService, retryPolicies);
        NotificationService service = new NotificationService(dispatcher);

        // -- Feature 1: Message Templates --
        System.out.println("=== Feature 1: Message Templates ===\n");

        NotificationTemplate orderTemplate = new NotificationTemplate("order_shipped",
                "Hello {{name}}, your order #{{orderId}} has been shipped! Track at {{trackingUrl}}");

        NotificationTemplate otpTemplate = new NotificationTemplate("otp",
                "Hi {{name}}, your OTP is {{otp}}. Valid for {{expiry}} minutes.");

        // User with all channels active
        preferenceService.savePreference(
                new UserPreference("user1", EnumSet.of(ChannelType.EMAIL, ChannelType.SMS, ChannelType.PUSH)));

        // Using LinkedHashMap to preserve insertion order for consistent output
        Map<String, String> orderContext = new LinkedHashMap<>();
        orderContext.put("name", "Alice");
        orderContext.put("orderId", "ORD-9842");
        orderContext.put("trackingUrl", "https://track.example.com/9842");
        service.sendNotification("user1", orderTemplate, orderContext);

        System.out.println();
        Map<String, String> otpContext = new LinkedHashMap<>();
        otpContext.put("name", "Alice");
        otpContext.put("otp", "482913");
        otpContext.put("expiry", "5");
        service.sendNotification("user1", otpTemplate, otpContext);

        // -- Feature 2: Opt-Out --
        System.out.println("\n\n=== Feature 2: Per-User Opt-Out ===\n");

        // Bob prefers Email + SMS + Push, but opts out of SMS
        UserPreference bobPrefs = new UserPreference("user2",
                EnumSet.of(ChannelType.EMAIL, ChannelType.SMS, ChannelType.PUSH),
                EnumSet.of(ChannelType.SMS));

        preferenceService.savePreference(bobPrefs);

        System.out.println("  Bob opted out of SMS. Active channels: " + bobPrefs.getActiveChannels());
        Map<String, String> bobOrderContext = new LinkedHashMap<>();
        bobOrderContext.put("name", "Bob");
        bobOrderContext.put("orderId", "ORD-1234");
        bobOrderContext.put("trackingUrl", "https://track.example.com/1234");
        service.sendNotification("user2", orderTemplate, bobOrderContext);

        // Bob opts back into SMS
        System.out.println("\n  Bob opts back into SMS:");
        bobPrefs.optIn(ChannelType.SMS);
        System.out.println("  Active channels: " + bobPrefs.getActiveChannels());
        Map<String, String> bobOtpContext = new LinkedHashMap<>();
        bobOtpContext.put("name", "Bob");
        bobOtpContext.put("otp", "991122");
        bobOtpContext.put("expiry", "3");
        service.sendNotification("user2", otpTemplate, bobOtpContext);

        // Charlie opts out of everything
        System.out.println("\n  Charlie opts out of ALL channels:");
        UserPreference charliePrefs = new UserPreference("user3",
                EnumSet.of(ChannelType.EMAIL, ChannelType.PUSH),
                EnumSet.of(ChannelType.EMAIL, ChannelType.PUSH));
        preferenceService.savePreference(charliePrefs);

        service.sendNotification(new Notification("user3", "This should not be delivered"));
    }
}
