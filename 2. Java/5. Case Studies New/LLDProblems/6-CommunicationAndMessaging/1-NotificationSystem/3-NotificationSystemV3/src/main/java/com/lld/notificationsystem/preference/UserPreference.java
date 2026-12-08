package com.lld.notificationsystem.preference;

import com.lld.notificationsystem.enums.ChannelType;

import java.util.EnumSet;
import java.util.Set;

public class UserPreference {
    private final String userId;
    private final Set<ChannelType> preferredChannels;
    private final Set<ChannelType> optedOutChannels;

    public UserPreference(String userId, Set<ChannelType> preferredChannels) {
        this(userId, preferredChannels, EnumSet.noneOf(ChannelType.class));
    }

    public UserPreference(String userId, Set<ChannelType> preferredChannels, Set<ChannelType> optedOutChannels) {
        this.userId = userId;
        this.preferredChannels = preferredChannels;
        this.optedOutChannels = optedOutChannels;
    }

    public String getUserId() { return userId; }
    public Set<ChannelType> getPreferredChannels() { return preferredChannels; }
    public Set<ChannelType> getOptedOutChannels() { return optedOutChannels; }

    // Returns channels that are preferred AND not opted-out
    public Set<ChannelType> getActiveChannels() {
        EnumSet<ChannelType> active = EnumSet.copyOf(preferredChannels);
        active.removeAll(optedOutChannels);
        return active;
    }

    public void optOut(ChannelType channel) { optedOutChannels.add(channel); }
    public void optIn(ChannelType channel) { optedOutChannels.remove(channel); }
}
