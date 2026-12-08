package com.lld.notificationsystem.dispatcher;

import com.lld.notificationsystem.channel.NotificationChannel;
import com.lld.notificationsystem.channel.NotificationChannelFactory;
import com.lld.notificationsystem.entities.Notification;
import com.lld.notificationsystem.enums.ChannelType;
import com.lld.notificationsystem.preference.UserPreference;
import com.lld.notificationsystem.preference.UserPreferenceService;

import java.util.Map;

public class NotificationDispatcher {
    private final UserPreferenceService preferenceService;
    private final int maxRetries;
    private final Map<ChannelType, NotificationChannel> channelOverride;

    public NotificationDispatcher(UserPreferenceService preferenceService, int maxRetries) {
        this(preferenceService, maxRetries, null);
    }

    public NotificationDispatcher(UserPreferenceService preferenceService, int maxRetries,
                                  Map<ChannelType, NotificationChannel> channelOverride) {
        this.preferenceService = preferenceService;
        this.maxRetries = maxRetries;
        this.channelOverride = channelOverride;
    }

    public void dispatch(Notification notification) {
        UserPreference preference = preferenceService.getPreference(notification.getUserId());

        for (ChannelType channelType : preference.getPreferredChannels()) {
            NotificationChannel channel = (channelOverride != null && channelOverride.containsKey(channelType))
                    ? channelOverride.get(channelType)
                    : NotificationChannelFactory.getChannel(channelType);

            sendWithRetry(channel, channelType, notification);
        }
    }

    private void sendWithRetry(NotificationChannel channel, ChannelType type, Notification notification) {
        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            boolean success = channel.send(notification);
            if (success) return;

            if (attempt < maxRetries) {
                System.out.println("    [" + type + "] Retrying... (" + attempt + "/" + maxRetries + ")");
            }
        }
        System.out.println("    [" + type + "] FAILED after " + maxRetries + " retries for " + notification.getUserId());
    }
}
