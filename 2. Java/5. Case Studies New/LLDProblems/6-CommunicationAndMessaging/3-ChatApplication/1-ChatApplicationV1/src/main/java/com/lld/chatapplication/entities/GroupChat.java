package com.lld.chatapplication.entities;

import java.util.Collection;

// A multi-user chat with a display name.
// Supports dynamic membership: users can join and leave.
// Messages from after a user joins are visible to them;
// messages from before are also visible (since history is shared).
public class GroupChat extends Chat {

    private final String groupName;

    public GroupChat(String chatId, String groupName, Collection<User> members) {
        super(chatId);
        this.groupName = groupName;
        participants.addAll(members); // Initial members added at creation
    }

    public String getGroupName() { return groupName; }

    // Add a new member to the group.
    // Idempotent: if already a member, does nothing.
    public void addMember(User user) {
        if (!participants.contains(user)) {
            participants.add(user);
            System.out.printf("    [%s] joined group '%s'%n", user.getName(), groupName);
        }
    }

    // Remove a member from the group.
    // After removal, they won't receive new messages.
    public void removeMember(User user) {
        participants.remove(user);
        System.out.printf("    [%s] left group '%s'%n", user.getName(), groupName);
    }
}
