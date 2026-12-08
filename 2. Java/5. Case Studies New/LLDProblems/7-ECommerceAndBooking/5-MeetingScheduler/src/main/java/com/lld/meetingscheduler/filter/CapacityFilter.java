package com.lld.meetingscheduler.filter;

import com.lld.meetingscheduler.entities.Room;

import java.util.ArrayList;
import java.util.List;

public class CapacityFilter implements RoomFilter {
    private final int minCapacity;

    public CapacityFilter(int minCapacity) { this.minCapacity = minCapacity; }

    @Override
    public List<Room> filter(List<Room> rooms) {
        List<Room> result = new ArrayList<>();
        for (Room r : rooms) {
            if (r.getCapacity() >= minCapacity) result.add(r);
        }
        return result;
    }
}
