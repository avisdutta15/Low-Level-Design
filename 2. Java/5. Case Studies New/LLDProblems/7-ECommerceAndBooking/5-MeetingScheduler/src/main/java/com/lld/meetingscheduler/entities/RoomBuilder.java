package com.lld.meetingscheduler.entities;

import com.lld.meetingscheduler.enums.Feature;

import java.util.HashSet;
import java.util.Set;

public class RoomBuilder {
    private final String id;
    private final String name;
    private final int capacity;
    private final Set<Feature> features = new HashSet<>();

    public RoomBuilder(String id, String name, int capacity) {
        this.id = id;
        this.name = name;
        this.capacity = capacity;
    }

    public RoomBuilder withTV() { features.add(Feature.TV); return this; }
    public RoomBuilder withWhiteboard() { features.add(Feature.WHITEBOARD); return this; }
    public RoomBuilder withAC() { features.add(Feature.AC); return this; }
    public RoomBuilder withProjector() { features.add(Feature.PROJECTOR); return this; }

    public Room build() { return new Room(id, name, capacity, features); }
}
