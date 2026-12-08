package com.lld.notificationsystem.channel;

import com.lld.notificationsystem.enums.ChannelType;

public class NotificationChannelFactory {
    public static NotificationChannel getChannel(ChannelType channelType) {
        return switch (channelType) {
            case EMAIL -> new EmailChannel();
            case SMS -> new SmsChannel();
            case PUSH -> new PushChannel();
        };
    }
}
