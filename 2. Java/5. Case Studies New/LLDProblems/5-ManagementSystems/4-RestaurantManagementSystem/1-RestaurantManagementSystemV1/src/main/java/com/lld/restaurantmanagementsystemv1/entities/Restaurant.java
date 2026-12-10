package com.lld.restaurantmanagementsystemv1.entities;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

// Top-level entity. A restaurant chain has multiple branches.
public class Restaurant {
    private final String name;
    private final Map<String, Branch> branches = new LinkedHashMap<>();

    public Restaurant(String name) {
        this.name = name;
    }

    public Branch addBranch(String id, String address) {
        Branch branch = new Branch(id, address);
        branches.put(id, branch);
        return branch;
    }

    public Branch getBranch(String id) { return branches.get(id); }
    public String getName() { return name; }
    public Map<String, Branch> getBranches() { return Collections.unmodifiableMap(branches); }
}
