package com.lld.chatapplication;

import com.lld.chatapplication.entities.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class Main {

    public static void main(String[] args) {
        ChatService chatService = new ChatService();

        User alice = new User("alice", "Alice");
        User bob = new User("bob", "Bob");
        User charlie = new User("charlie", "Charlie");

        chatService.registerUser(alice);
        chatService.registerUser(bob);
        chatService.registerUser(charlie);

        // -- One-on-One (same as V1) --
        System.out.println("=== One-on-One: Alice <-> Bob ===\n");
        OneOnOneChat dm = chatService.createOneOnOneChat(alice, bob);

        chatService.sendMessage(dm.getChatId(), "alice", "Hey Bob!");
        chatService.sendMessage(dm.getChatId(), "bob", "Hey Alice!");

        // -- Group Chat --
        System.out.println("\n=== Group Chat: Project Team ===\n");
        GroupChat group = chatService.createGroupChat("Project Team",
                Arrays.asList(alice, bob, charlie));

        chatService.sendMessage(group.getChatId(), "alice", "Welcome everyone!");
        chatService.sendMessage(group.getChatId(), "bob", "Thanks!");
        chatService.sendMessage(group.getChatId(), "charlie", "Hi all!");

        // -- Concurrent Sends (proves thread-safety) --
        System.out.println("\n=== Concurrent Sends (10 messages from 3 users) ===\n");

        List<CompletableFuture<Void>> futures = new ArrayList<>();
        String[] senders = { "alice", "bob", "charlie" };
        for (int i = 0; i < 10; i++) {
            int msgNum = i;
            String sender = senders[msgNum % 3];
            futures.add(CompletableFuture.runAsync(() ->
                    chatService.sendMessage(group.getChatId(), sender,
                            "Concurrent msg #" + msgNum)
            ));
        }
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        // -- Verify history ordering --
        System.out.println("\n=== Full History (should have 13 messages, all ordered) ===\n");
        List<Message> history = chatService.getHistory(group.getChatId());
        for (int i = 0; i < history.size(); i++) {
            System.out.printf("  [%d] %s%n", i, history.get(i));
        }
        System.out.println("\n  Total: " + history.size() + " messages");

        // Verify timestamps are non-decreasing (ordering preserved)
        boolean ordered = true;
        for (int i = 1; i < history.size(); i++) {
            if (history.get(i).getTimestamp().isBefore(history.get(i - 1).getTimestamp())) {
                ordered = false;
                break;
            }
        }
        System.out.println("  Ordering preserved: " + ordered);

        // -- Concurrent AddMember + SendMessage (no crash) --
        System.out.println("\n=== Concurrent Add + Send (no crash) ===\n");
        User dave = new User("dave", "Dave");
        chatService.registerUser(dave);

        CompletableFuture<Void> addTask = CompletableFuture.runAsync(() ->
                ((GroupChat) chatService.getChat(group.getChatId())).addMember(dave));
        CompletableFuture<Void> sendTask = CompletableFuture.runAsync(() ->
                chatService.sendMessage(group.getChatId(), "alice", "Message during add"));

        CompletableFuture.allOf(addTask, sendTask).join();
        System.out.println("  No crash -- thread-safe!");
    }
}
