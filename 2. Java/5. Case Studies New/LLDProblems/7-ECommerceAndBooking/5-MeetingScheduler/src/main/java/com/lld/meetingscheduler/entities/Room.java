package com.lld.meetingscheduler.entities;

import com.lld.meetingscheduler.enums.Feature;

import java.util.*;

public class Room {
    private final String id;
    private final String name;
    private final int capacity;
    private final Set<Feature> features;
    private final List<Meeting> meetings = new ArrayList<>();
    private final Object lock = new Object();

    public Room(String id, String name, int capacity, Set<Feature> features) {
        this.id = id;
        this.name = name;
        this.capacity = capacity;
        this.features = Collections.unmodifiableSet(features);
    }

    public boolean hasFeatures(Set<Feature> required) {
        return features.containsAll(required);
    }

    public boolean isAvailable(TimeSlot slot) {
        synchronized (lock) {
            for (Meeting m : meetings) {
                if (m.getTimeSlot().overlaps(slot))
                    return false;
            }
            return true;
        }
    }

    public boolean book(Meeting meeting) {
        synchronized (lock) {
            for (Meeting m : meetings) {
                if (m.getTimeSlot().overlaps(meeting.getTimeSlot())) return false;
            }
            meetings.add(meeting);
            return true;
        }
    }

    public boolean cancel(String meetingId) {
        synchronized (lock) {
            for (int i = 0; i < meetings.size(); i++) {
                Meeting meeting = meetings.get(i);
                if (meeting.getId().equals(meetingId)) {
                    meetings.remove(i);
                    return true;
                }
            }
        }
        return false;
    }

    public String getId() {return id;}

    public String getName() {return name;}

    public int getCapacity() {return capacity;}

    public Set<Feature> getFeatures() {return features;}

    // Defensive copy -- returns a snapshot, not a live reference to the internal list
    // Because unmodifiableList restricts add() and remove()
    // But if someone is iterating the list and someone added some meetings in the
    // original meetings list, the iterator might get a ConcurrentModificationException
    // If the list was CopyOnWriteArrayList, this defensive copy was not necessary
    public List<Meeting> getMeetings() {
        synchronized (lock) {
            return Collections.unmodifiableList(new ArrayList<>(meetings));
        }
    }
}
