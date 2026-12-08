package com.lld.restaurantmanagementsystemv2.entities;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Restaurant {
    private final String name;
    private final Map<String, Branch> branches = new ConcurrentHashMap<>();

    public Restaurant(String name) { this.name = name; }
    public void addBranch(Branch branch) { branches.put(branch.getId(), branch); }
    public Branch getBranch(String branchId) { return branches.get(branchId); }
    public String getName() { return name; }
}
