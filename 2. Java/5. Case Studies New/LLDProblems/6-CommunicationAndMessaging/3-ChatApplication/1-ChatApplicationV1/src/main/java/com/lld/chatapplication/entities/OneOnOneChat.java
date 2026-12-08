package com.lld.chatapplication.entities;

// A direct message (DM) between exactly two users.
// Participants are fixed at creation -- no add/remove.
// The chatId is deterministic: "dm:{sortedId1}:{sortedId2}"
// This ensures that Alice->Bob and Bob->Alice resolve to the same chat.
public class OneOnOneChat extends Chat {

    public OneOnOneChat(String chatId, User user1, User user2) {
        super(chatId);
        participants.add(user1);
        participants.add(user2);
        // Exactly 2 participants, no more, no less
    }
}
