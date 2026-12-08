package com.lld.socialnetwork.entities;

import com.lld.socialnetwork.enums.SocialEvent;
import com.lld.socialnetwork.enums.Visibility;
import com.lld.socialnetwork.feed.FeedStrategy;
import com.lld.socialnetwork.observer.*;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class SocialNetwork {
    private final ConcurrentHashMap<String, User> users = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Post> allPosts = new ConcurrentHashMap<>();
    private final CopyOnWriteArrayList<SocialObserver> observers = new CopyOnWriteArrayList<>();
    private final FeedStrategy feedStrategy;

    public SocialNetwork(FeedStrategy feedStrategy) {
        this.feedStrategy = feedStrategy;
    }

    //  Setup 
    public void registerUser(User user) { users.put(user.getId(), user); }
    public void subscribe(SocialObserver o) { observers.add(o); }

    private void notify(SocialEvent event, String targetUserId, String message) {
        SocialNotification n = new SocialNotification(event, targetUserId, message);
        for (SocialObserver o : observers) o.onEvent(n);
    }

    //  Connections 
    public void follow(String userId, String targetId) {
        User user = getUser(userId);
        User target = getUser(targetId);
        if (userId.equals(targetId)) throw new RuntimeException("Cannot follow yourself");

        user.addFollowing(targetId);
        target.addFollower(userId);
        notify(SocialEvent.NEW_FOLLOWER, targetId, user.getName() + " started following you");
    }

    public void unfollow(String userId, String targetId) {
        User user = getUser(userId);
        User target = getUser(targetId);
        user.removeFollowing(targetId);
        target.removeFollower(userId);
    }

    public void addFriend(String userId, String targetId) {
        follow(userId, targetId);
        follow(targetId, userId);
    }

    public void removeFriend(String userId, String targetId) {
        unfollow(userId, targetId);
        unfollow(targetId, userId);
    }

    //  Posts (PUSH model -- fan-out on write) 
    public Post createPost(String userId, String content, Visibility visibility) {
        User author = getUser(userId);
        Post post = new Post(author, content, visibility);
        author.addPost(post);
        allPosts.put(post.getId(), post);

        // Fan-out to followers' inboxes
        for (String followerId : author.getFollowers()) {
            User follower = users.get(followerId);
            if (follower != null && canView(follower, post)) {
                follower.addToInbox(post);
            }
        }

        // Notify followers
        for (String followerId : author.getFollowers()) {
            notify(SocialEvent.NEW_POST, followerId, author.getName() + " posted: \"" + truncate(content, 30) + "\"");
        }
        return post;
    }

    //  Like 
    public void likePost(String userId, String postId) {
        User user = getUser(userId);
        Post post = getPost(postId);
        if (!canView(user, post)) throw new RuntimeException("Cannot view this post");
        post.like(userId);
        if (!userId.equals(post.getAuthor().getId())) {
            notify(SocialEvent.POST_LIKED, post.getAuthor().getId(),
                    user.getName() + " liked your post");
        }
    }

    public void unlikePost(String userId, String postId) {
        getUser(userId);
        getPost(postId).unlike(userId);
    }

    //  Comment 
    public Comment commentOnPost(String userId, String postId, String text) {
        User user = getUser(userId);
        Post post = getPost(postId);
        if (!canView(user, post)) throw new RuntimeException("Cannot view this post");
        Comment comment = new Comment(user, text);
        post.addComment(comment);
        if (!userId.equals(post.getAuthor().getId())) {
            notify(SocialEvent.POST_COMMENTED, post.getAuthor().getId(),
                    user.getName() + " commented: \"" + truncate(text, 30) + "\"");
        }
        return comment;
    }

    //  Feed 
    public List<Post> getFeed(String userId, int count) {
        User user = getUser(userId);
        List<Post> inbox = user.getInbox();
        // Re-filter by visibility (connections may have changed since push)
        inbox.removeIf(post -> !canView(user, post));
        return feedStrategy.generate(inbox, count);
    }

    //  Profile 
    public User getProfile(String userId) { return getUser(userId); }

    //  Visibility 
    private boolean canView(User viewer, Post post) {
        if (post.getVisibility() == Visibility.PUBLIC) return true;
        if (post.getVisibility() == Visibility.PRIVATE)
            return viewer.getId().equals(post.getAuthor().getId());
        if (post.getVisibility() == Visibility.FRIENDS_ONLY)
            return viewer.isFollowing(post.getAuthor().getId()) &&
                   post.getAuthor().isFollowing(viewer.getId());
        return false;
    }

    private String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }

    private User getUser(String id) {
        User u = users.get(id);
        if (u == null) throw new RuntimeException("User not found: " + id);
        return u;
    }

    private Post getPost(String id) {
        Post p = allPosts.get(id);
        if (p == null) throw new RuntimeException("Post not found: " + id);
        return p;
    }
}
