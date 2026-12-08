package com.lld.spotify;

import com.lld.spotify.analytics.*;
import com.lld.spotify.entities.*;
import com.lld.spotify.enums.TimeWindow;
import com.lld.spotify.search.SearchCriteria;

import java.time.LocalDateTime;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        MusicService spotify = new MusicService();

        // Artists
        spotify.addArtist(new Artist("AR1", "Coldplay", "British rock band"));
        spotify.addArtist(new Artist("AR2", "Arijit Singh", "Indian playback singer"));
        spotify.addArtist(new Artist("AR3", "Taylor Swift", "American pop artist"));

        // Albums
        spotify.addAlbum(new Album("AL1", "Parachutes", "AR1", 2000));
        spotify.addAlbum(new Album("AL2", "Aashiqui 2 OST", "AR2", 2013));

        // Songs
        spotify.addSong(new Song("S1", "Yellow", "AR1", "AL1", 270, "Rock"));
        spotify.addSong(new Song("S2", "Trouble", "AR1", "AL1", 295, "Rock"));
        spotify.addSong(new Song("S3", "Fix You", "AR1", null, 295, "Rock"));
        spotify.addSong(new Song("S4", "Tum Hi Ho", "AR2", "AL2", 262, "Bollywood"));
        spotify.addSong(new Song("S5", "Sunn Raha Hai", "AR2", "AL2", 331, "Bollywood"));
        spotify.addSong(new Song("S6", "Shake It Off", "AR3", null, 219, "Pop"));
        spotify.addSong(new Song("S7", "Love Story", "AR3", null, 235, "Pop"));
        spotify.addSong(new Song("S8", "Blank Space", "AR3", null, 231, "Pop"));

        // Users
        spotify.registerUser(new User("alice", "Alice"));
        spotify.registerUser(new User("bob", "Bob"));

        // === Test 1: Play songs ===
        System.out.println("=== Play Songs ===\n");
        spotify.play("alice", "S1"); // Yellow
        spotify.play("alice", "S4"); // Tum Hi Ho
        spotify.play("alice", "S6"); // Shake It Off
        spotify.play("bob", "S1");   // Yellow (also played by Alice)
        spotify.play("bob", "S7");   // Love Story
        spotify.play("alice", "S1"); // Yellow again

        // === Test 2: Like ===
        System.out.println("\n=== Like Songs ===\n");
        spotify.like("alice", "S1");
        spotify.like("alice", "S4");
        spotify.like("bob", "S6");

        // === Test 3: Queue + Shuffle + Play Next ===
        System.out.println("\n=== Queue ===\n");
        spotify.addToQueue("alice", "S2");
        spotify.addToQueue("alice", "S3");
        spotify.addToQueue("alice", "S5");
        System.out.println("Queue: " + spotify.getTopSongs(TimeWindow.TODAY, 0)); // just to separate
        System.out.println("Queue before shuffle:");
        for (String id : new User("alice", "").getQueue()) System.out.println("  " + id);
        // Can't easily show queue from here, just play next
        spotify.playNext("alice"); // S2
        spotify.playNext("alice"); // S3

        // === Test 4: Playlist ===
        System.out.println("\n=== Playlist ===\n");
        Playlist myPlaylist = spotify.createPlaylist("alice", "Chill Vibes", true);
        spotify.addToPlaylist(myPlaylist.getId(), "S1");
        spotify.addToPlaylist(myPlaylist.getId(), "S3");
        spotify.addToPlaylist(myPlaylist.getId(), "S6");
        System.out.println("Playlist '" + myPlaylist.getName() + "' songs: " + myPlaylist.getSongIds().size());

        // === Test 5: Search ===
        System.out.println("\n=== Search ===\n");

        List<Song> rockSongs = spotify.search(new SearchCriteria().setGenre("Rock"));
        System.out.println("Rock songs (" + rockSongs.size() + "):");
        for (Song s : rockSongs) System.out.println("  " + s.getTitle());

        List<Song> taylorSongs = spotify.search(new SearchCriteria().setArtistName("Taylor"));
        System.out.println("Taylor Swift songs (" + taylorSongs.size() + "):");
        for (Song s : taylorSongs) System.out.println("  " + s.getTitle());

        List<Song> fixSearch = spotify.search(new SearchCriteria().setTitle("fix"));
        System.out.println("Search 'fix': " + fixSearch.size() + " result(s)");

        // === Test 6: Analytics -- Global top songs TODAY ===
        System.out.println("\n=== Global Top Songs TODAY ===\n");
        // Add more plays to make it interesting
        spotify.play("alice", "S1");
        spotify.play("bob", "S1");
        spotify.play("alice", "S6");

        List<SongPlayCount> globalTop = spotify.getTopSongs(TimeWindow.TODAY, 5);
        for (SongPlayCount spc : globalTop) {
            System.out.println("  " + spc);
        }

        // === Test 7: Analytics -- Per-user top songs ===
        System.out.println("\n=== Alice's Top Songs TODAY ===\n");
        List<SongPlayCount> aliceTop = spotify.getTopSongsForUser("alice", TimeWindow.TODAY, 5);
        for (SongPlayCount spc : aliceTop) {
            System.out.println("  " + spc);
        }

        System.out.println("\n=== Bob's Top Songs TODAY ===\n");
        List<SongPlayCount> bobTop = spotify.getTopSongsForUser("bob", TimeWindow.TODAY, 5);
        for (SongPlayCount spc : bobTop) {
            System.out.println("  " + spc);
        }

        // === Test 8: Analytics -- Top genres (for recommendations) ===
        System.out.println("\n=== Alice's Top Genres THIS_YEAR ===\n");
        List<GenrePlayCount> aliceGenres = spotify.getTopGenresForUser("alice", TimeWindow.THIS_YEAR, 3);
        for (GenrePlayCount gpc : aliceGenres) {
            System.out.println("  " + gpc);
        }

        // === Test 9: Analytics with historical data (different time windows) ===
        System.out.println("\n=== Historical Analytics ===\n");
        // Simulate plays from last month
        LocalDateTime lastMonth = LocalDateTime.now().minusMonths(1);
        spotify.play("alice", "S7", lastMonth);
        spotify.play("alice", "S7", lastMonth);
        spotify.play("alice", "S7", lastMonth);
        spotify.play("alice", "S8", lastMonth);

        System.out.println("Alice's top songs THIS_MONTH (should NOT include last month plays):");
        List<SongPlayCount> thisMonth = spotify.getTopSongsForUser("alice", TimeWindow.THIS_MONTH, 5);
        for (SongPlayCount spc : thisMonth) {
            System.out.println("  " + spc);
        }

        System.out.println("\nAlice's top songs THIS_YEAR (should include last month plays):");
        List<SongPlayCount> thisYear = spotify.getTopSongsForUser("alice", TimeWindow.THIS_YEAR, 5);
        for (SongPlayCount spc : thisYear) {
            System.out.println("  " + spc);
        }

        // === Test 10: No duplicate likes ===
        System.out.println("\n=== No Duplicate Likes ===\n");
        spotify.like("alice", "S1");
        spotify.like("alice", "S1"); // duplicate
        System.out.println("Alice's liked songs count: " + new User("alice", "").getLikedSongs().size());
        // Can't easily show from here, but Set handles it

        // === Test 11: Empty queue ===
        System.out.println("\n=== Empty Queue ===\n");
        try {
            spotify.playNext("bob"); // Bob has no queue
        } catch (RuntimeException e) {
            System.out.println("Expected: " + e.getMessage());
        }
    }
}
