package com.lld.chatapplication.entities;

import java.util.Collection;

// A multi-user chat with a display name.
// Supports dynamic membership: users can join and leave.
// Thread-safe: CopyOnWriteArraySet handles concurrent add/remove safely.
public class GroupChat extends Chat {

    private final String groupName;

    public GroupChat(String chatId, String groupName, Collection<User> members) {
        super(chatId);
        this.groupName = groupName;
        participants.addAll(members); // CopyOnWriteArraySet.addAll is atomic
    }

    public String getGroupName() { return groupName; }

    // Thread-safe add: CopyOnWriteArraySet.add is atomic.
    // If two threads call addMember simultaneously, both succeed without corruption.
    // Returns silently if already a member (set semantics).
    public void addMember(User user) {
        if (participants.add(user)) { // Returns true if actually added (wasn't already present)
            System.out.printf("    [%s] joined group '%s'%n", user.getName(), groupName);
        }
    }

    // Thread-safe remove: CopyOnWriteArraySet.remove is atomic.
    // Safe even during concurrent sendMessage iteration.
    public void removeMember(User user) {
        participants.remove(user);
        System.out.printf("    [%s] left group '%s'%n", user.getName(), groupName);
    }
}
