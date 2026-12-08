package com.lld.socialnetwork;

import com.lld.socialnetwork.entities.*;
import com.lld.socialnetwork.enums.Visibility;
import com.lld.socialnetwork.feed.*;
import com.lld.socialnetwork.observer.PushNotificationObserver;

import java.util.List;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        SocialNetwork network = new SocialNetwork(new ChronologicalFeed());
        network.subscribe(new PushNotificationObserver());

        // Users
        network.registerUser(new User("alice", "Alice", "Engineer at BigTech"));
        network.registerUser(new User("bob", "Bob", "Photographer"));
        network.registerUser(new User("charlie", "Charlie", "Foodie & Traveler"));
        network.registerUser(new User("diana", "Diana", "Artist"));

        // === Test 1: Follow + Feed ===
        System.out.println("=== Follow + Feed ===\n");
        network.follow("bob", "alice");     // Bob follows Alice
        network.follow("charlie", "alice"); // Charlie follows Alice
        network.follow("charlie", "bob");   // Charlie follows Bob

        // Alice posts -- should appear in Bob's and Charlie's feed
        Post p1 = network.createPost("alice", "Just deployed a new microservice!", Visibility.PUBLIC);
        Thread.sleep(10);
        Post p2 = network.createPost("alice", "Coffee and code -- perfect morning", Visibility.PUBLIC);
        Thread.sleep(10);

        // Bob posts -- should appear in Charlie's feed
        Post p3 = network.createPost("bob", "Sunset at the beach 🌅", Visibility.PUBLIC);

        System.out.println("\nCharlie's feed (follows Alice + Bob):");
        List<Post> charlieFeed = network.getFeed("charlie", 10);
        for (Post p : charlieFeed) {
            System.out.println("  [" + p.getAuthor().getName() + "] " + p.getContent());
        }

        System.out.println("\nBob's feed (follows Alice only):");
        List<Post> bobFeed = network.getFeed("bob", 10);
        for (Post p : bobFeed) {
            System.out.println("  [" + p.getAuthor().getName() + "] " + p.getContent());
        }

        // === Test 2: Like + Comment ===
        System.out.println("\n=== Like + Comment ===\n");
        network.likePost("bob", p1.getId());
        network.likePost("charlie", p1.getId());
        network.commentOnPost("bob", p1.getId(), "Nice work!");
        network.commentOnPost("charlie", p1.getId(), "What stack?");
        System.out.println("Post likes: " + p1.getLikeCount() + " | Comments: " + p1.getComments().size());

        // === Test 3: Ranked Feed ===
        System.out.println("\n=== Ranked Feed (engagement-based) ===\n");
        SocialNetwork rankedNetwork = new SocialNetwork(new RankedFeed());
        rankedNetwork.subscribe(new PushNotificationObserver());
        rankedNetwork.registerUser(new User("u1", "User1", ""));
        rankedNetwork.registerUser(new User("u2", "User2", ""));
        rankedNetwork.follow("u2", "u1");

        Post viral = rankedNetwork.createPost("u1", "This post went viral", Visibility.PUBLIC);
        Post boring = rankedNetwork.createPost("u1", "Just a regular post", Visibility.PUBLIC);

        // Make viral post popular
        rankedNetwork.registerUser(new User("l1", "Liker1", ""));
        rankedNetwork.registerUser(new User("l2", "Liker2", ""));
        rankedNetwork.likePost("l1", viral.getId());
        rankedNetwork.likePost("l2", viral.getId());
        rankedNetwork.commentOnPost("l1", viral.getId(), "Amazing!");

        List<Post> rankedFeed = rankedNetwork.getFeed("u2", 10);
        System.out.println("Ranked feed (viral first):");
        for (Post p : rankedFeed) {
            int score = p.getLikeCount() * 2 + p.getComments().size() * 3;
            System.out.println("  [score=" + score + "] " + p.getContent());
        }

        // === Test 4: Friends Only visibility ===
        System.out.println("\n=== Friends Only Visibility ===\n");
        network.addFriend("alice", "diana"); // mutual follow
        Post friendsPost = network.createPost("alice", "Secret project coming soon!", Visibility.FRIENDS_ONLY);

        // Diana is a friend -- should see it
        List<Post> dianaFeed = network.getFeed("diana", 10);
        boolean dianaCanSee = false;
        for (Post p : dianaFeed) {
            if (p.getId().equals(friendsPost.getId())) { dianaCanSee = true; break; }
        }
        System.out.println("Diana (friend) can see friends-only post: " + dianaCanSee);

        // Bob follows Alice but Alice doesn't follow Bob -- not friends
        List<Post> bobFeed2 = network.getFeed("bob", 10);
        boolean bobCanSee = false;
        for (Post p : bobFeed2) {
            if (p.getId().equals(friendsPost.getId())) { bobCanSee = true; break; }
        }
        System.out.println("Bob (not friend, just follower) can see: " + bobCanSee);

        // === Test 5: Private post ===
        System.out.println("\n=== Private Post ===\n");
        Post privatePost = network.createPost("alice", "My private diary entry", Visibility.PRIVATE);
        List<Post> bobFeed3 = network.getFeed("bob", 10);
        boolean bobSeesPrivate = false;
        for (Post p : bobFeed3) {
            if (p.getId().equals(privatePost.getId())) { bobSeesPrivate = true; break; }
        }
        System.out.println("Bob can see Alice's private post: " + bobSeesPrivate);

        // === Test 6: Unfollow -- posts stop appearing ===
        System.out.println("\n=== Unfollow ===\n");
        System.out.println("Bob's feed size before unfollow: " + network.getFeed("bob", 100).size());
        network.unfollow("bob", "alice");
        // New posts from Alice won't appear in Bob's feed
        network.createPost("alice", "Post after Bob unfollowed", Visibility.PUBLIC);
        // Bob's existing inbox still has old posts, but new ones won't be pushed
        System.out.println("Bob unfollowed Alice. New posts from Alice won't appear in Bob's feed.");

        // === Test 7: Profile ===
        System.out.println("\n=== Profile ===\n");
        User aliceProfile = network.getProfile("alice");
        System.out.println("Name: " + aliceProfile.getName());
        System.out.println("Bio: " + aliceProfile.getBio());
        System.out.println("Posts: " + aliceProfile.getPosts().size());
        System.out.println("Followers: " + aliceProfile.getFollowerCount());
        System.out.println("Following: " + aliceProfile.getFollowingCount());

        // === Test 8: Cannot follow self ===
        System.out.println("\n=== Self Follow ===\n");
        try {
            network.follow("alice", "alice");
        } catch (RuntimeException e) {
            System.out.println("Expected: " + e.getMessage());
        }

        // === Test 9: No duplicate likes ===
        System.out.println("\n=== No Duplicate Likes ===\n");
        network.likePost("bob", p3.getId());
        network.likePost("bob", p3.getId()); // duplicate
        System.out.println("Bob liked same post twice, like count: " + p3.getLikeCount() + " (should be 1)");
    }
}
