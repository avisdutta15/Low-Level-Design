package com.lld.socialnetwork.observer;

import com.lld.socialnetwork.enums.SocialEvent;

public class SocialNotification {
    private final SocialEvent event;
    private final String targetUserId;
    private final String message;

    public SocialNotification(SocialEvent event, String targetUserId, String message) {
        this.event = event;
        this.targetUserId = targetUserId;
        this.message = message;
    }

    public SocialEvent getEvent() { return event; }
    public String getTargetUserId() { return targetUserId; }
    public String getMessage() { return message; }
}
