package com.lld.notificationsystem.preference;

import com.lld.notificationsystem.enums.ChannelType;

import java.util.EnumSet;
import java.util.concurrent.ConcurrentHashMap;

public class UserPreferenceService {
    private final ConcurrentHashMap<String, UserPreference> preferences = new ConcurrentHashMap<>();

    public void savePreference(UserPreference preference) {
        preferences.put(preference.getUserId(), preference);
    }

    public UserPreference getPreference(String userId) {
        return preferences.computeIfAbsent(userId,
                id -> new UserPreference(id, EnumSet.of(ChannelType.EMAIL)));
    }
}
