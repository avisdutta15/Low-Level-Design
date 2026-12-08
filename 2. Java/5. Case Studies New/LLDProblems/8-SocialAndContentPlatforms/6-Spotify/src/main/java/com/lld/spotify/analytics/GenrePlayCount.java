package com.lld.spotify.analytics;

public class GenrePlayCount {
    private final String genre;
    private final int playCount;

    public GenrePlayCount(String genre, int playCount) {
        this.genre = genre;
        this.playCount = playCount;
    }

    public String getGenre() { return genre; }
    public int getPlayCount() { return playCount; }

    @Override
    public String toString() { return genre + " -- " + playCount + " plays"; }
}
