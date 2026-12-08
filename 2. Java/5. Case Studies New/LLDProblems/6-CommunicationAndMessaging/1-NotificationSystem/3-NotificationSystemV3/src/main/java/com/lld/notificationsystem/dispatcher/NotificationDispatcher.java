package com.lld.notificationsystem.dispatcher;

import com.lld.notificationsystem.channel.NotificationChannel;
import com.lld.notificationsystem.channel.NotificationChannelFactory;
import com.lld.notificationsystem.entities.Notification;
import com.lld.notificationsystem.enums.ChannelType;
import com.lld.notificationsystem.preference.UserPreference;
import com.lld.notificationsystem.preference.UserPreferenceService;
import com.lld.notificationsystem.retry.RetryPolicy;
import com.lld.notificationsystem.retry.SimpleRetryPolicy;

import java.util.Map;
import java.util.Set;

public class NotificationDispatcher {
    private final UserPreferenceService preferenceService;
    private final Map<ChannelType, RetryPolicy> retryPolicies;
    private final RetryPolicy defaultPolicy;

    public NotificationDispatcher(UserPreferenceService preferenceService,
                                  Map<ChannelType, RetryPolicy> retryPolicies) {
        this.preferenceService = preferenceService;
        this.retryPolicies = retryPolicies;
        this.defaultPolicy = new SimpleRetryPolicy(3);
    }

    public void dispatch(Notification notification) {
        UserPreference preference = preferenceService.getPreference(notification.getUserId());

        // V3: uses getActiveChannels() instead of getPreferredChannels()
        Set<ChannelType> activeChannels = preference.getActiveChannels();

        if (activeChannels.isEmpty()) {
            System.out.println("    No active channels for " + notification.getUserId() + " (all opted-out)");
            return;
        }

        for (ChannelType channelType : activeChannels) {
            NotificationChannel channel = NotificationChannelFactory.getChannel(channelType);
            RetryPolicy policy = retryPolicies.getOrDefault(channelType, defaultPolicy);

            policy.execute(() -> channel.send(notification), channelType.toString());
        }
    }
}
