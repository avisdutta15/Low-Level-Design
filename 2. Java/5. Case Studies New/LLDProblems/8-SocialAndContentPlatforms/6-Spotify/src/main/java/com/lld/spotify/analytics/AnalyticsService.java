package com.lld.spotify.analytics;

import com.lld.spotify.entities.Song;
import com.lld.spotify.enums.TimeWindow;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class AnalyticsService {
    private final List<PlayRecord> allRecords = new CopyOnWriteArrayList<>();
    private final Map<String, Song> songLookup; // reference to catalog

    public AnalyticsService(Map<String, Song> songLookup) {
        this.songLookup = songLookup;
    }

    public void recordPlay(String userId, String songId) {
        allRecords.add(new PlayRecord(userId, songId));
    }

    // For testing with specific timestamps
    public void recordPlay(String userId, String songId, LocalDateTime timestamp) {
        allRecords.add(new PlayRecord(userId, songId, timestamp));
    }

    //  Global top songs 
    public List<SongPlayCount> getTopSongs(TimeWindow window, int limit) {
        LocalDateTime cutoff = getCutoff(window);
        Map<String, Integer> counts = new HashMap<>();
        for (PlayRecord record : allRecords) {
            if (record.getTimestamp().isAfter(cutoff)) {
                counts.merge(record.getSongId(), 1, Integer::sum);
            }
        }
        return toSongPlayCounts(counts, limit);
    }

    //  Per-user top songs 
    public List<SongPlayCount> getTopSongsForUser(String userId, TimeWindow window, int limit) {
        LocalDateTime cutoff = getCutoff(window);
        Map<String, Integer> counts = new HashMap<>();
        for (PlayRecord record : allRecords) {
            if (record.getUserId().equals(userId) && record.getTimestamp().isAfter(cutoff)) {
                counts.merge(record.getSongId(), 1, Integer::sum);
            }
        }
        return toSongPlayCounts(counts, limit);
    }

    //  Per-user top genres (for recommendations) 
    public List<GenrePlayCount> getTopGenresForUser(String userId, TimeWindow window, int limit) {
        LocalDateTime cutoff = getCutoff(window);
        Map<String, Integer> genreCounts = new HashMap<>();
        for (PlayRecord record : allRecords) {
            if (record.getUserId().equals(userId) && record.getTimestamp().isAfter(cutoff)) {
                Song song = songLookup.get(record.getSongId());
                if (song != null) {
                    genreCounts.merge(song.getGenre(), 1, Integer::sum);
                }
            }
        }

        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(genreCounts.entrySet());
        sorted.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));

        List<GenrePlayCount> result = new ArrayList<>();
        for (int i = 0; i < Math.min(limit, sorted.size()); i++) {
            result.add(new GenrePlayCount(sorted.get(i).getKey(), sorted.get(i).getValue()));
        }
        return result;
    }

    private List<SongPlayCount> toSongPlayCounts(Map<String, Integer> counts, int limit) {
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(counts.entrySet());
        sorted.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));

        List<SongPlayCount> result = new ArrayList<>();
        for (int i = 0; i < Math.min(limit, sorted.size()); i++) {
            Song song = songLookup.get(sorted.get(i).getKey());
            if (song != null) {
                result.add(new SongPlayCount(song, sorted.get(i).getValue()));
            }
        }
        return result;
    }

    private LocalDateTime getCutoff(TimeWindow window) {
        LocalDate today = LocalDate.now();
        return switch (window) {
            case TODAY -> today.atStartOfDay();
            case THIS_WEEK -> today.with(DayOfWeek.MONDAY).atStartOfDay();
            case THIS_MONTH -> today.withDayOfMonth(1).atStartOfDay();
            case THIS_YEAR -> today.withDayOfYear(1).atStartOfDay();
        };
    }
}
