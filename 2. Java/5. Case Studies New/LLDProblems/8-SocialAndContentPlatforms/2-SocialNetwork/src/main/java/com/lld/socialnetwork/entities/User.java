package com.lld.socialnetwork.entities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class User {
    private final String id;
    private final String name;
    private final String bio;
    private final Set<String> following = ConcurrentHashMap.newKeySet();
    private final Set<String> followers = ConcurrentHashMap.newKeySet();
    private final List<Post> posts = new CopyOnWriteArrayList<>();
    private final List<Post> feedInbox = new CopyOnWriteArrayList<>();
    private static final int MAX_INBOX_SIZE = 200;

    public User(String id, String name, String bio) {
        this.id = id;
        this.name = name;
        this.bio = bio;
    }

    public void addFollowing(String userId) { following.add(userId); }
    public void removeFollowing(String userId) { following.remove(userId); }
    public void addFollower(String userId) { followers.add(userId); }
    public void removeFollower(String userId) { followers.remove(userId); }
    public boolean isFollowing(String userId) { return following.contains(userId); }

    // Bidirectional check -- both follow each other
    public boolean isFriend(String userId) { return following.contains(userId) && followers.contains(userId); }

    public void addPost(Post post) { posts.add(post); }

    // PUSH model -- posts pushed here by fan-out
    public void addToInbox(Post post) {
        feedInbox.add(0, post); // newest first
        // Trim inbox to max size
        while (feedInbox.size() > MAX_INBOX_SIZE) {
            feedInbox.remove(feedInbox.size() - 1);
        }
    }

    public List<Post> getInbox() { return new ArrayList<>(feedInbox); }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getBio() { return bio; }
    public Set<String> getFollowing() { return Collections.unmodifiableSet(following); }
    public Set<String> getFollowers() { return Collections.unmodifiableSet(followers); }
    public List<Post> getPosts() { return Collections.unmodifiableList(posts); }
    public int getFollowerCount() { return followers.size(); }
    public int getFollowingCount() { return following.size(); }
}
