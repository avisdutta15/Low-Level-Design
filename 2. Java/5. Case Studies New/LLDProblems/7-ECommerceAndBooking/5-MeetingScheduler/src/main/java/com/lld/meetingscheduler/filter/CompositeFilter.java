package com.lld.meetingscheduler.filter;

import com.lld.meetingscheduler.entities.Room;

import java.util.ArrayList;
import java.util.List;

public class CompositeFilter implements RoomFilter {
    private final List<RoomFilter> filters = new ArrayList<>();

    public CompositeFilter add(RoomFilter filter) {
        filters.add(filter);
        return this;
    }

    @Override
    public List<Room> filter(List<Room> rooms) {
        List<Room> result = rooms;
        for (RoomFilter f : filters) {
            result = f.filter(result);
        }
        return result;
    }
}
