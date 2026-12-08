package com.lld.socialnetwork.entities;

import com.lld.socialnetwork.enums.Visibility;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class Post {
    private final String id;
    private final User author;
    private final String content;
    private final LocalDateTime timestamp;
    private final Visibility visibility;
    private final Set<String> likes = ConcurrentHashMap.newKeySet();
    private final List<Comment> comments = new CopyOnWriteArrayList<>();

    public Post(User author, String content, Visibility visibility) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.author = author;
        this.content = content;
        this.visibility = visibility;
        this.timestamp = LocalDateTime.now();
    }

    public void like(String userId) { likes.add(userId); }
    public void unlike(String userId) { likes.remove(userId); }
    public void addComment(Comment comment) { comments.add(comment); }
    public int getLikeCount() { return likes.size(); }
    public boolean isLikedBy(String userId) { return likes.contains(userId); }

    public String getId() { return id; }
    public User getAuthor() { return author; }
    public String getContent() { return content; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public Visibility getVisibility() { return visibility; }
    public Set<String> getLikes() { return likes; }
    public List<Comment> getComments() { return comments; }
}
