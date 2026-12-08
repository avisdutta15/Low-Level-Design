package com.lld.meetingscheduler.filter;

import com.lld.meetingscheduler.entities.Room;

import java.util.List;

public interface RoomFilter {
    List<Room> filter(List<Room> rooms);
}
