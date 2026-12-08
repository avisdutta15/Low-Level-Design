package com.lld.spotify.search;

public class SearchCriteria {
    private String title;
    private String artistName;
    private String genre;

    public SearchCriteria() {}
    public SearchCriteria setTitle(String t) { this.title = t; return this; }
    public SearchCriteria setArtistName(String a) { this.artistName = a; return this; }
    public SearchCriteria setGenre(String g) { this.genre = g; return this; }

    public String getTitle() { return title; }
    public String getArtistName() { return artistName; }
    public String getGenre() { return genre; }
}
