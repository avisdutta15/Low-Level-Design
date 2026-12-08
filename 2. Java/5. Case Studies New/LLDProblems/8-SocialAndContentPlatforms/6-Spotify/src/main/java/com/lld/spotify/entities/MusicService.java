package com.lld.spotify.entities;

import com.lld.spotify.analytics.*;
import com.lld.spotify.enums.TimeWindow;
import com.lld.spotify.search.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MusicService {
    private final ConcurrentHashMap<String, User> users = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Song> songs = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Artist> artists = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Album> albums = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Playlist> playlists = new ConcurrentHashMap<>();
    private final AnalyticsService analytics;
    private final SearchService searchService = new SearchService();

    public MusicService() {
        this.analytics = new AnalyticsService(songs);
    }

    //  Setup 
    public void addArtist(Artist a) { artists.put(a.getId(), a); }
    public void addAlbum(Album a) { albums.put(a.getId(), a); }
    public void registerUser(User u) { users.put(u.getId(), u); }

    public void addSong(Song s) {
        songs.put(s.getId(), s);
        Artist artist = artists.get(s.getArtistId());
        if (artist != null) artist.addSong(s.getId());
        if (s.getAlbumId() != null) {
            Album album = albums.get(s.getAlbumId());
            if (album != null) album.addSong(s.getId());
        }
    }

    //  Play 
    public void play(String userId, String songId) {
        User user = getUser(userId);
        Song song = getSong(songId);
        Artist artist = artists.get(song.getArtistId());
        String artistName = artist != null ? artist.getName() : "Unknown";
        analytics.recordPlay(userId, songId);
        System.out.println("▶ Now playing: " + artistName + " -- " + song.getTitle());
    }

    // Play with custom timestamp (for testing analytics)
    public void play(String userId, String songId, LocalDateTime timestamp) {
        getUser(userId);
        getSong(songId);
        analytics.recordPlay(userId, songId, timestamp);
    }

    //  Queue 
    public void addToQueue(String userId, String songId) {
        getUser(userId).addToQueue(songId);
        System.out.println("Added to queue: " + getSong(songId).getTitle());
    }

    public void playNext(String userId) {
        User user = getUser(userId);
        String songId = user.pollQueue();
        if (songId == null) throw new RuntimeException("Queue is empty");
        play(userId, songId);
    }

    public void shuffle(String userId) {
        getUser(userId).shuffleQueue();
        System.out.println("Queue shuffled");
    }

    //  Like / Unlike 
    public void like(String userId, String songId) {
        getUser(userId).likeSong(songId);
        System.out.println("♥ Liked: " + getSong(songId).getTitle());
    }

    public void unlike(String userId, String songId) {
        getUser(userId).unlikeSong(songId);
    }

    //  Playlist 
    public Playlist createPlaylist(String userId, String name, boolean isPublic) {
        User user = getUser(userId);
        Playlist playlist = new Playlist(name, userId, isPublic);
        playlists.put(playlist.getId(), playlist);
        user.addPlaylistId(playlist.getId());
        System.out.println("Created playlist: " + name + (isPublic ? " (public)" : " (private)"));
        return playlist;
    }

    public void addToPlaylist(String playlistId, String songId) {
        Playlist playlist = getPlaylist(playlistId);
        getSong(songId);
        playlist.addSong(songId);
    }

    public void removeFromPlaylist(String playlistId, String songId) {
        getPlaylist(playlistId).removeSong(songId);
    }

    //  Search 
    public List<Song> search(SearchCriteria criteria) {
        return searchService.search(songs.values(), artists, criteria);
    }

    //  Analytics 
    public List<SongPlayCount> getTopSongs(TimeWindow window, int limit) {
        return analytics.getTopSongs(window, limit);
    }

    public List<SongPlayCount> getTopSongsForUser(String userId, TimeWindow window, int limit) {
        return analytics.getTopSongsForUser(userId, window, limit);
    }

    public List<GenrePlayCount> getTopGenresForUser(String userId, TimeWindow window, int limit) {
        return analytics.getTopGenresForUser(userId, window, limit);
    }

    //  Getters 
    public Artist getArtist(String id) { return artists.get(id); }
    public Song getSongObj(String id) { return songs.get(id); }

    private User getUser(String id) {
        User u = users.get(id);
        if (u == null) throw new RuntimeException("User not found: " + id);
        return u;
    }

    private Song getSong(String id) {
        Song s = songs.get(id);
        if (s == null) throw new RuntimeException("Song not found: " + id);
        return s;
    }

    private Playlist getPlaylist(String id) {
        Playlist p = playlists.get(id);
        if (p == null) throw new RuntimeException("Playlist not found: " + id);
        return p;
    }
}
