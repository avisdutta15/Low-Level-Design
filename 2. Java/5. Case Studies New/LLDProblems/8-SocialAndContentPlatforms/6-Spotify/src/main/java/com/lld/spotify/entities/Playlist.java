package com.lld.spotify.entities;

import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

public class Playlist {
    private final String id;
    private final String name;
    private final String ownerId;
    private final List<String> songIds = new CopyOnWriteArrayList<>();
    private final boolean isPublic;

    public Playlist(String name, String ownerId, boolean isPublic) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.name = name;
        this.ownerId = ownerId;
        this.isPublic = isPublic;
    }

    public void addSong(String songId) { if (!songIds.contains(songId)) songIds.add(songId); }
    public void removeSong(String songId) { songIds.remove(songId); }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getOwnerId() { return ownerId; }
    public List<String> getSongIds() { return Collections.unmodifiableList(songIds); }
    public boolean isPublic() { return isPublic; }
}
