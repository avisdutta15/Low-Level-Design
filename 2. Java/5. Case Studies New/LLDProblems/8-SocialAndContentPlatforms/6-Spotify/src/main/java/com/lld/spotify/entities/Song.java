package com.lld.spotify.entities;

public class Song {
    private final String id;
    private final String title;
    private final String artistId;
    private final String albumId; // nullable for singles
    private final int durationSeconds;
    private final String genre;

    public Song(String id, String title, String artistId, String albumId, int durationSeconds, String genre) {
        this.id = id;
        this.title = title;
        this.artistId = artistId;
        this.albumId = albumId;
        this.durationSeconds = durationSeconds;
        this.genre = genre;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getArtistId() { return artistId; }
    public String getAlbumId() { return albumId; }
    public int getDurationSeconds() { return durationSeconds; }
    public String getGenre() { return genre; }
}
