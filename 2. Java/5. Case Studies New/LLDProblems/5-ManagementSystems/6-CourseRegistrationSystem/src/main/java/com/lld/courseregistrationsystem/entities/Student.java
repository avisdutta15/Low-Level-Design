package com.lld.courseregistrationsystem.entities;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

// A student who can register for courses.
// registeredCourses uses ConcurrentHashMap.newKeySet() for thread-safe add/remove/contains.
public class Student {
    private final String id;
    private final String name;
    private final String email;

    // Thread-safe set of course codes this student is registered for.
    // ConcurrentHashMap.newKeySet() gives us a concurrent Set backed by ConcurrentHashMap.
    private final Set<String> registeredCourses = ConcurrentHashMap.newKeySet();

    public Student(String id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
    }

    public boolean isRegisteredFor(String courseCode) {
        return registeredCourses.contains(courseCode);
    }

    // Returns true if actually added (wasn't already present).
    public boolean addCourse(String courseCode) {
        return registeredCourses.add(courseCode);
    }

    public boolean removeCourse(String courseCode) {
        return registeredCourses.remove(courseCode);
    }

    public Set<String> getRegisteredCourses() {
        return Collections.unmodifiableSet(registeredCourses);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }

    @Override
    public String toString() {
        return String.format("%s (%s)", name, id);
    }
}
