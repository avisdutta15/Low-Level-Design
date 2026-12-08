package com.lld.amazon.search;

public class SearchCriteria {
    private String name;
    private String category;
    private Double minPrice;
    private Double maxPrice;
    private Double minRating;

    public SearchCriteria() {}

    public SearchCriteria setName(String name) { this.name = name; return this; }
    public SearchCriteria setCategory(String category) { this.category = category; return this; }
    public SearchCriteria setMinPrice(Double minPrice) { this.minPrice = minPrice; return this; }
    public SearchCriteria setMaxPrice(Double maxPrice) { this.maxPrice = maxPrice; return this; }
    public SearchCriteria setMinRating(Double minRating) { this.minRating = minRating; return this; }

    public String getName() { return name; }
    public String getCategory() { return category; }
    public Double getMinPrice() { return minPrice; }
    public Double getMaxPrice() { return maxPrice; }
    public Double getMinRating() { return minRating; }
}
