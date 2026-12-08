package com.lld.chatapplication;

import com.lld.chatapplication.entities.*;

import java.util.Arrays;
import java.util.List;

public class Main {

    public static void main(String[] args) {
        ChatService chatService = new ChatService();

        // Register users
        User alice = new User("alice", "Alice");
        User bob = new User("bob", "Bob");
        User charlie = new User("charlie", "Charlie");

        chatService.registerUser(alice);
        chatService.registerUser(bob);
        chatService.registerUser(charlie);

        // -- One-on-One Chat --
        // Creates a DM with chatId "dm:alice:bob" (sorted)
        System.out.println("=== One-on-One: Alice <-> Bob ===\n");
        OneOnOneChat dm = chatService.createOneOnOneChat(alice, bob);

        chatService.sendMessage(dm.getChatId(), "alice", "Hey Bob, how's it going?");
        chatService.sendMessage(dm.getChatId(), "bob", "Hey Alice! All good, you?");
        chatService.sendMessage(dm.getChatId(), "alice", "Great! Want to join the project group?");

        // -- Group Chat --
        // Creates a group with Alice and Bob as initial members
        System.out.println("\n=== Group Chat: Project Team ===\n");
        GroupChat group = chatService.createGroupChat("Project Team", Arrays.asList(alice, bob));

        chatService.sendMessage(group.getChatId(), "alice", "Welcome to the project team!");
        chatService.sendMessage(group.getChatId(), "bob", "Thanks! Excited to start.");

        // Charlie joins the group dynamically
        System.out.println();
        ((GroupChat) chatService.getChat(group.getChatId())).addMember(charlie);
        chatService.sendMessage(group.getChatId(), "charlie", "Hi everyone! Just joined.");
        chatService.sendMessage(group.getChatId(), "alice", "Welcome Charlie!");

        // -- View Chat History --
        // getHistory returns all messages in the order they were sent
        System.out.println("\n=== Chat History: Project Team ===\n");
        List<Message> history = chatService.getHistory(group.getChatId());
        for (Message msg : history) {
            System.out.println("  " + msg);
        }

        // -- Demonstrate immutability: history preserves order --
        System.out.println("\n  Total messages in group: " + history.size());
        System.out.println("  First message: " + history.get(0).getContent());
        System.out.println("  Last message: " + history.get(history.size() - 1).getContent());
    }
}
