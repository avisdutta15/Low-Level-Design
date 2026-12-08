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

public class NotificationDispatcher {
    private final UserPreferenceService preferenceService;
    private final Map<ChannelType, RetryPolicy> retryPolicies;
    private final Map<ChannelType, NotificationChannel> channelOverride;
    private final RetryPolicy defaultPolicy;

    public NotificationDispatcher(UserPreferenceService preferenceService,
                                  Map<ChannelType, RetryPolicy> retryPolicies) {
        this(preferenceService, retryPolicies, null);
    }

    public NotificationDispatcher(UserPreferenceService preferenceService,
                                  Map<ChannelType, RetryPolicy> retryPolicies,
                                  Map<ChannelType, NotificationChannel> channelOverride) {
        this.preferenceService = preferenceService;
        this.retryPolicies = retryPolicies;
        this.channelOverride = channelOverride;
        this.defaultPolicy = new SimpleRetryPolicy(3);
    }

    public void dispatch(Notification notification) {
        UserPreference preference = preferenceService.getPreference(notification.getUserId());

        for (ChannelType channelType : preference.getPreferredChannels()) {
            NotificationChannel channel = (channelOverride != null && channelOverride.containsKey(channelType))
                    ? channelOverride.get(channelType)
                    : NotificationChannelFactory.getChannel(channelType);

            // Get the retry policy for this channel type (or default)
            RetryPolicy policy = retryPolicies.getOrDefault(channelType, defaultPolicy);

            policy.execute(() -> channel.send(notification), channelType.toString());
        }
    }
}
