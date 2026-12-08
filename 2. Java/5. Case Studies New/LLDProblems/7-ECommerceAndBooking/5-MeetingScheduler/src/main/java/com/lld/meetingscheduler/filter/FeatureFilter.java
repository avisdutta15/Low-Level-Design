package com.lld.meetingscheduler.filter;

import com.lld.meetingscheduler.entities.Room;
import com.lld.meetingscheduler.enums.Feature;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class FeatureFilter implements RoomFilter {
    private final Set<Feature> required;

    public FeatureFilter(Set<Feature> required) { this.required = required; }

    @Override
    public List<Room> filter(List<Room> rooms) {
        List<Room> result = new ArrayList<>();
        for (Room r : rooms) {
            if (r.hasFeatures(required)) result.add(r);
        }
        return result;
    }
}
