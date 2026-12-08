package com.lld.meetingscheduler.filter;

import com.lld.meetingscheduler.entities.Room;
import com.lld.meetingscheduler.entities.TimeSlot;

import java.util.ArrayList;
import java.util.List;

public class AvailabilityFilter implements RoomFilter {
    private final TimeSlot timeSlot;

    public AvailabilityFilter(TimeSlot timeSlot) { this.timeSlot = timeSlot; }

    @Override
    public List<Room> filter(List<Room> rooms) {
        List<Room> result = new ArrayList<>();
        for (Room r : rooms) {
            if (r.isAvailable(timeSlot)) result.add(r);
        }
        return result;
    }
}
