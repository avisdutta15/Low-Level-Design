package com.lld.googlecalendar.entities;

import com.lld.googlecalendar.enums.EventVisibility;

import java.util.List;
import java.util.UUID;

public class Event {
    private final String id;
    private final String title;
    private final TimeSlot timeSlot;
    private final User organizer;
    private final List<Invitee> invitees;
    private final String roomId; // nullable
    private final RecurrenceRule recurrence; // nullable
    private final EventVisibility visibility;

    public Event(String title, TimeSlot timeSlot, User organizer, List<Invitee> invitees,
                 String roomId, RecurrenceRule recurrence, EventVisibility visibility) {
        this.id = UUID.randomUUID().toString();
        this.title = title;
        this.timeSlot = timeSlot;
        this.organizer = organizer;
        this.invitees = invitees;
        this.roomId = roomId;
        this.recurrence = recurrence;
        this.visibility = visibility;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public TimeSlot getTimeSlot() { return timeSlot; }
    public User getOrganizer() { return organizer; }
    public List<Invitee> getInvitees() { return invitees; }
    public String getRoomId() { return roomId; }
    public RecurrenceRule getRecurrence() { return recurrence; }
    public EventVisibility getVisibility() { return visibility; }
    public boolean isRecurring() { return recurrence != null; }
}
