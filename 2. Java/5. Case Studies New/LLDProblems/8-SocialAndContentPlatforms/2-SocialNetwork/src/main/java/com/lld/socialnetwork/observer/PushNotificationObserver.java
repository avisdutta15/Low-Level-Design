package com.lld.socialnetwork.observer;

public class PushNotificationObserver implements SocialObserver {
    @Override
    public void onEvent(SocialNotification n) {
        System.out.println("[Push > " + n.getTargetUserId() + "] " + n.getEvent() + " | " + n.getMessage());
    }
}
