package com.lld.spotify.analytics;

import com.lld.spotify.entities.Song;

public class SongPlayCount {
    private final Song song;
    private final int playCount;

    public SongPlayCount(Song song, int playCount) {
        this.song = song;
        this.playCount = playCount;
    }

    public Song getSong() { return song; }
    public int getPlayCount() { return playCount; }

    @Override
    public String toString() {
        return song.getTitle() + " -- " + playCount + " plays";
    }
}
