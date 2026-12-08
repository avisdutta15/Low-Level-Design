package com.lld.taskmanagementsystemv2.entities;

import java.util.Objects;

// Categorization label for tasks.
// Equality based on name so HashSet deduplicates by tag name.
public class Tag {
    private final String name;

    public Tag(String name) { this.name = name; }

    public String getName() { return name; }

    @Override
    public String toString() { return name; }

    @Override
    public int hashCode() { return Objects.hash(name); }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof Tag t && t.name.equals(name);
    }
}
