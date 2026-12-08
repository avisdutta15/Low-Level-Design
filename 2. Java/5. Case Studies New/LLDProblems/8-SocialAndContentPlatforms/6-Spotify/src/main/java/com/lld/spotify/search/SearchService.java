package com.lld.spotify.search;

import com.lld.spotify.entities.Artist;
import com.lld.spotify.entities.Song;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public class SearchService {
    public List<Song> search(Collection<Song> songs, Map<String, Artist> artists, SearchCriteria criteria) {
        List<Song> result = new ArrayList<>();
        for (Song s : songs) {
            if (criteria.getTitle() != null &&
                !s.getTitle().toLowerCase().contains(criteria.getTitle().toLowerCase())) continue;
            if (criteria.getGenre() != null &&
                !s.getGenre().equalsIgnoreCase(criteria.getGenre())) continue;
            if (criteria.getArtistName() != null) {
                Artist artist = artists.get(s.getArtistId());
                if (artist == null || !artist.getName().toLowerCase().contains(criteria.getArtistName().toLowerCase()))
                    continue;
            }
            result.add(s);
        }
        return result;
    }
}
