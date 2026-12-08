package com.lld.meetingscheduler.entities;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class Meeting {
    private final String id;
    private final Room room;
    private final TimeSlot timeSlot;
    private final User organizer;
    private final List<User> participants;

    public Meeting(Room room, TimeSlot timeSlot, User organizer, List<User> participants) {
        this.id = UUID.randomUUID().toString();
        this.room = room;
        this.timeSlot = timeSlot;
        this.organizer = organizer;
        this.participants = Collections.unmodifiableList(participants);
    }

    public String getId() { return id; }
    public Room getRoom() { return room; }
    public TimeSlot getTimeSlot() { return timeSlot; }
    public User getOrganizer() { return organizer; }
    public List<User> getParticipants() { return participants; }
}
