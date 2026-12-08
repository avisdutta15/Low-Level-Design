package com.lld.chatapplication.entities;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// ChatService is the public API for the chat system.
// It manages user registration, chat creation, message sending, and history retrieval.
// Uses ConcurrentHashMap for thread-safe lookups (same as V1 -- already thread-safe).
public class ChatService {

    private final ConcurrentHashMap<String, User> users = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Chat> chats = new ConcurrentHashMap<>();

    public void registerUser(User user) {
        users.putIfAbsent(user.getId(), user);
    }

    public User getUser(String userId) {
        User user = users.get(userId);
        if (user != null) return user;
        throw new IllegalArgumentException("User '" + userId + "' not found");
    }

    public OneOnOneChat createOneOnOneChat(User user1, User user2) {
        String[] ids = { user1.getId(), user2.getId() };
        Arrays.sort(ids);
        String chatId = "dm:" + ids[0] + ":" + ids[1];

        Chat existing = chats.get(chatId);
        if (existing != null) {
            return (OneOnOneChat) existing;
        }

        OneOnOneChat chat = new OneOnOneChat(chatId, user1, user2);
        chats.putIfAbsent(chatId, chat);
        return chat;
    }

    public GroupChat createGroupChat(String groupName, Collection<User> members) {
        String chatId = "group:" + UUID.randomUUID().toString().replace("-", "").substring(0, 6);
        GroupChat chat = new GroupChat(chatId, groupName, members);
        chats.putIfAbsent(chatId, chat);
        return chat;
    }

    public Chat getChat(String chatId) {
        Chat chat = chats.get(chatId);
        if (chat != null) return chat;
        throw new IllegalArgumentException("Chat '" + chatId + "' not found");
    }

    public void sendMessage(String chatId, String senderId, String content) {
        Chat chat = getChat(chatId);
        User sender = getUser(senderId);
        chat.sendMessage(sender, content);
    }

    public List<Message> getHistory(String chatId) {
        return getChat(chatId).getHistory();
    }
}
