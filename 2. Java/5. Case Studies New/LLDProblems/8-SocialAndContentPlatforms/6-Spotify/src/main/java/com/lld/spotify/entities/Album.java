package com.lld.spotify.entities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Album {
    private final String id;
    private final String title;
    private final String artistId;
    private final List<String> songIds = new ArrayList<>();
    private final int releaseYear;

    public Album(String id, String title, String artistId, int releaseYear) {
        this.id = id;
        this.title = title;
        this.artistId = artistId;
        this.releaseYear = releaseYear;
    }

    public void addSong(String songId) { songIds.add(songId); }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getArtistId() { return artistId; }
    public List<String> getSongIds() { return Collections.unmodifiableList(songIds); }
    public int getReleaseYear() { return releaseYear; }
}
