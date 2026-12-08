package com.lld.spotify.entities;

import java.util.ArrayList;
import java.util.List;

public class Artist {
    private final String id;
    private final String name;
    private final String bio;
    private final List<String> songIds = new ArrayList<>();
    private final List<String> albumIds = new ArrayList<>();

    public Artist(String id, String name, String bio) {
        this.id = id;
        this.name = name;
        this.bio = bio;
    }

    public void addSong(String songId) { songIds.add(songId); }
    public void addAlbum(String albumId) { albumIds.add(albumId); }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getBio() { return bio; }
    public List<String> getSongIds() { return songIds; }
    public List<String> getAlbumIds() { return albumIds; }
}
