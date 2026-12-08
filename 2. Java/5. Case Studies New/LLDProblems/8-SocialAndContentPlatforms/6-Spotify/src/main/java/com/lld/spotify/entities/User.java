package com.lld.spotify.entities;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class User {
    private final String id;
    private final String name;
    private final Set<String> likedSongs = ConcurrentHashMap.newKeySet();
    private final List<String> playlistIds = new CopyOnWriteArrayList<>();
    private final LinkedList<String> playQueue = new LinkedList<>();
    private final Object queueLock = new Object();

    public User(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public void likeSong(String songId) { likedSongs.add(songId); }
    public void unlikeSong(String songId) { likedSongs.remove(songId); }
    public boolean hasLiked(String songId) { return likedSongs.contains(songId); }
    public void addPlaylistId(String id) { playlistIds.add(id); }

    public void addToQueue(String songId) { synchronized (queueLock) { playQueue.add(songId); } }

    public String pollQueue() { synchronized (queueLock) { return playQueue.poll(); } }

    public void shuffleQueue() {
        synchronized (queueLock) { Collections.shuffle(playQueue); }
    }

    public List<String> getQueue() {
        synchronized (queueLock) { return new ArrayList<>(playQueue); }
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public Set<String> getLikedSongs() { return likedSongs; }
    public List<String> getPlaylistIds() { return playlistIds; }
}
