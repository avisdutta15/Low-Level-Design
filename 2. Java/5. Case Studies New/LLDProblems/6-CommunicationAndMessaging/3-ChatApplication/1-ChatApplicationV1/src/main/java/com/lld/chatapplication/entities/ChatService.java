package com.lld.chatapplication.entities;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// ChatService is the public API for the chat system.
// It manages user registration, chat creation, message sending, and history retrieval.
// Uses ConcurrentHashMap for thread-safe lookups (multiple threads can register/send concurrently).
public class ChatService {

    // Thread-safe registry of all users by ID
    private final ConcurrentHashMap<String, User> users = new ConcurrentHashMap<>();

    // Thread-safe registry of all chats by chatId
    private final ConcurrentHashMap<String, Chat> chats = new ConcurrentHashMap<>();

    // Register a user so they can participate in chats
    public void registerUser(User user) {
        users.putIfAbsent(user.getId(), user);
    }

    // Look up a user by ID. Throws if not found.
    public User getUser(String userId) {
        User user = users.get(userId);
        if (user != null) return user;
        throw new IllegalArgumentException("User '" + userId + "' not found");
    }

    // Create a one-on-one DM between two users.
    // Uses sorted IDs for a deterministic chatId -- calling with (Alice, Bob) or (Bob, Alice)
    // returns the same chat. If the chat already exists, returns the existing one.
    public OneOnOneChat createOneOnOneChat(User user1, User user2) {
        // Sort IDs to create a canonical key: "dm:alice:bob" regardless of argument order
        String[] ids = { user1.getId(), user2.getId() };
        Arrays.sort(ids);
        String chatId = "dm:" + ids[0] + ":" + ids[1];

        // Return existing if already created (idempotent)
        Chat existing = chats.get(chatId);
        if (existing != null) {
            return (OneOnOneChat) existing;
        }

        OneOnOneChat chat = new OneOnOneChat(chatId, user1, user2);
        chats.putIfAbsent(chatId, chat);
        return chat;
    }

    // Create a new group chat with a display name and initial members.
    // Each group gets a unique random chatId (not deterministic like DMs).
    public GroupChat createGroupChat(String groupName, Collection<User> members) {
        String chatId = "group:" + UUID.randomUUID().toString().replace("-", "").substring(0, 6);
        GroupChat chat = new GroupChat(chatId, groupName, members);
        chats.putIfAbsent(chatId, chat);
        return chat;
    }

    // Look up a chat by ID. Throws if not found.
    public Chat getChat(String chatId) {
        Chat chat = chats.get(chatId);
        if (chat != null) return chat;
        throw new IllegalArgumentException("Chat '" + chatId + "' not found");
    }

    // Send a message to a chat. Resolves sender from userId, then delegates to Chat.sendMessage.
    // This is the main entry point for sending messages.
    public void sendMessage(String chatId, String senderId, String content) {
        Chat chat = getChat(chatId);
        User sender = getUser(senderId);
        chat.sendMessage(sender, content); // -> create msg -> append history -> notify participants
    }

    // Retrieve the full message history for a chat (ordered by timestamp).
    // Returns a snapshot -- new messages after this call won't appear in the result.
    public List<Message> getHistory(String chatId) {
        return getChat(chatId).getHistory();
    }
}
