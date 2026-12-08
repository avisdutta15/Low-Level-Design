package com.lld.splitwise.repository;

import com.lld.splitwise.entities.Group;

import java.util.HashMap;
import java.util.Map;

public class GroupRepo {
    private final Map<String, Group> groups = new HashMap<>();

    public void save(Group group) {
        groups.put(group.getId(), group);
    }

    public Group findById(String id) {
        return groups.get(id);
    }
}
