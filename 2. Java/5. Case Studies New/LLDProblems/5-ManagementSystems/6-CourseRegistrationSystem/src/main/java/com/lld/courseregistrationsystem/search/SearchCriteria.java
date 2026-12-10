package com.lld.courseregistrationsystem.search;

// Fluent search criteria for course search. Null fields = match-all.
// Same pattern as Library's SearchCriteria and Amazon's ProductSearchCriteria.
public class SearchCriteria {
    private String code;
    private String name;
    private String instructor;
    private Boolean availableOnly;

    public SearchCriteria() {}

    public SearchCriteria setCode(String code) { this.code = code; return this; }
    public SearchCriteria setName(String name) { this.name = name; return this; }
    public SearchCriteria setInstructor(String instructor) { this.instructor = instructor; return this; }
    public SearchCriteria setAvailableOnly(Boolean availableOnly) { this.availableOnly = availableOnly; return this; }

    public String getCode() { return code; }
    public String getName() { return name; }
    public String getInstructor() { return instructor; }
    public Boolean getAvailableOnly() { return availableOnly; }
}
