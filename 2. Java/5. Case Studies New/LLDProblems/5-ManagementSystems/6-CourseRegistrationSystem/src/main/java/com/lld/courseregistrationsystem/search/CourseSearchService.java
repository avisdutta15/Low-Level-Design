package com.lld.courseregistrationsystem.search;

import com.lld.courseregistrationsystem.entities.Course;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

// Stream-based filter chain for course search.
// Null fields in SearchCriteria are ignored (match-all).
// Same pattern as Library's BookSearchService.
public class CourseSearchService {

    public List<Course> search(Collection<Course> courses, SearchCriteria criteria) {
        return courses.stream()
                // Code: partial match, case-insensitive
                .filter(c -> criteria.getCode() == null ||
                        c.getCode().toLowerCase().contains(criteria.getCode().toLowerCase()))
                // Name: partial match, case-insensitive
                .filter(c -> criteria.getName() == null ||
                        c.getName().toLowerCase().contains(criteria.getName().toLowerCase()))
                // Instructor: partial match, case-insensitive
                .filter(c -> criteria.getInstructor() == null ||
                        c.getInstructor().toLowerCase().contains(criteria.getInstructor().toLowerCase()))
                // Available only: filter where seats > 0
                .filter(c -> criteria.getAvailableOnly() == null ||
                        !criteria.getAvailableOnly() ||
                        c.getAvailableSeats() > 0)
                .collect(Collectors.toList());
    }
}
