package com.lld.googlecalendar.entities;

import com.lld.googlecalendar.enums.EventVisibility;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Calendar {
    private final String userId;
    private final List<Event> events = new ArrayList<>();
    private final Object lock = new Object();

    public Calendar(String userId) { this.userId = userId; }

    // Add unconditionally -- for invitees, conflict doesn't block (they RSVP later)
    public void addEventForInvitee(Event event) {
        synchronized (lock) {
            events.add(event);
        }
    }

    // Add with conflict check -- for organizer, conflict blocks creation
    public boolean addEvent(Event event) {
        synchronized (lock) {
            if (event.getVisibility() != EventVisibility.FREE) {
                for (Event e : events) {
                    if (e.getVisibility() != EventVisibility.FREE &&
                        e.getTimeSlot().overlaps(event.getTimeSlot())) return false;
                }
            }
            events.add(event);
            return true;
        }
    }

    public boolean removeEvent(String eventId) {
        synchronized (lock) {
            for (int i = 0; i < events.size(); i++) {
                if (events.get(i).getId().equals(eventId)) {
                    events.remove(i);
                    return true;
                }
            }
        }
        return false;
    }

    public boolean isAvailable(TimeSlot slot) {
        synchronized (lock) {
            for (Event e : events) {
                if (e.getVisibility() != EventVisibility.FREE &&
                    e.getTimeSlot().overlaps(slot)) return false;
            }
            return true;
        }
    }

    public List<TimeSlot> getBusySlots(TimeSlot range) {
        synchronized (lock) {
            List<TimeSlot> busy = new ArrayList<>();
            for (Event e : events) {
                if (e.getVisibility() != EventVisibility.FREE &&
                    e.getTimeSlot().overlaps(range)) {
                    busy.add(e.getTimeSlot());
                }
            }
            return busy;
        }
    }

    // Defensive copy
    public List<Event> getEvents() {
        synchronized (lock) {
            return Collections.unmodifiableList(new ArrayList<>(events));
        }
    }

    public String getUserId() { return userId; }
}
