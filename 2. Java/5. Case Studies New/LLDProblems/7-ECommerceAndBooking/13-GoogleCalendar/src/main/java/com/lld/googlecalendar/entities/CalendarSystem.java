package com.lld.googlecalendar.entities;

import com.lld.googlecalendar.enums.CalendarEventType;
import com.lld.googlecalendar.enums.RSVPStatus;
import com.lld.googlecalendar.observer.*;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class CalendarSystem {
    private final ConcurrentHashMap<String, User> users = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Calendar> calendars = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Event> allEvents = new ConcurrentHashMap<>();
    private final CopyOnWriteArrayList<CalendarObserver> observers = new CopyOnWriteArrayList<>();

    //  Setup 
    public void addUser(User user) {
        users.put(user.getId(), user);
        calendars.put(user.getId(), new Calendar(user.getId()));
    }

    //  Observer 
    public void subscribe(CalendarObserver o) { observers.add(o); }

    private void notifyObservers(CalendarEventData data) {
        for (CalendarObserver o : observers) o.onEvent(data);
    }

    //  Create Event 
    public Event createEvent(CreateEventRequest request) {
        User organizer = users.get(request.getOrganizerId());
        if (organizer == null) throw new RuntimeException("Organizer not found");

        // Resolve invitees
        List<Invitee> invitees = new ArrayList<>();
        for (String id : request.getInviteeIds()) {
            User u = users.get(id);
            if (u == null) throw new RuntimeException("User not found: " + id);
            invitees.add(new Invitee(u));
        }

        Event event = new Event(request.getTitle(), request.getTimeSlot(), organizer,
                invitees, request.getRoomId(), request.getRecurrence(), request.getVisibility());

        // Add to organizer's calendar
        Calendar orgCal = calendars.get(organizer.getId());
        if (!orgCal.addEvent(event)) {
            throw new RuntimeException("Organizer has a conflict at " + request.getTimeSlot());
        }

        // Add to each invitee's calendar (no conflict check -- invitee RSVPs later)
        for (Invitee invitee : invitees) {
            Calendar invCal = calendars.get(invitee.getUser().getId());
            if (invCal != null) {
                invCal.addEventForInvitee(event);
            }
        }

        allEvents.put(event.getId(), event);
        notifyObservers(new CalendarEventData(CalendarEventType.EVENT_CREATED,
                organizer.getName() + " created '" + event.getTitle() + "'", event));

        return event;
    }

    //  RSVP 
    public void respondToInvite(String eventId, String userId, RSVPStatus status) {
        Event event = allEvents.get(eventId);
        if (event == null) throw new RuntimeException("Event not found");

        Invitee invitee = null;
        for (Invitee inv : event.getInvitees()) {
            if (inv.getUser().getId().equals(userId)) { invitee = inv; break; }
        }
        if (invitee == null) throw new RuntimeException("User not invited to this event");

        invitee.setStatus(status);

        if (status == RSVPStatus.DECLINED) {
            Calendar cal = calendars.get(userId);
            if (cal != null) cal.removeEvent(eventId);
        }

        notifyObservers(new CalendarEventData(CalendarEventType.RSVP_UPDATED,
                invitee.getUser().getName() + " " + status + " '" + event.getTitle() + "'", event));
    }

    //  Cancel Event 
    public void cancelEvent(String eventId, String organizerId) {
        Event event = allEvents.remove(eventId);
        if (event == null) throw new RuntimeException("Event not found");
        if (!event.getOrganizer().getId().equals(organizerId))
            throw new RuntimeException("Only organizer can cancel");

        // Remove from organizer's calendar
        calendars.get(organizerId).removeEvent(eventId);

        // Remove from all invitees' calendars
        for (Invitee inv : event.getInvitees()) {
            Calendar cal = calendars.get(inv.getUser().getId());
            if (cal != null) cal.removeEvent(eventId);
        }

        notifyObservers(new CalendarEventData(CalendarEventType.EVENT_CANCELLED,
                event.getOrganizer().getName() + " cancelled '" + event.getTitle() + "'", event));
    }

    //  Find Free Slots 
    public List<TimeSlot> findFreeSlots(List<String> userIds, TimeSlot range, Duration duration) {
        // Collect all busy slots across users
        List<TimeSlot> allBusy = new ArrayList<>();
        for (String userId : userIds) {
            Calendar cal = calendars.get(userId);
            if (cal != null) {
                List<TimeSlot> busy = cal.getBusySlots(range);
                allBusy.addAll(busy);
            }
        }

        // Sort by start time
        allBusy.sort((a, b) -> a.getStart().compareTo(b.getStart()));

        // Merge overlapping busy slots
        List<TimeSlot> merged = new ArrayList<>();
        for (TimeSlot slot : allBusy) {
            if (merged.isEmpty() || !merged.get(merged.size() - 1).overlaps(slot)) {
                merged.add(slot);
            } else {
                TimeSlot last = merged.remove(merged.size() - 1);
                LocalDateTime mergedEnd = last.getEnd().isAfter(slot.getEnd()) ? last.getEnd() : slot.getEnd();
                merged.add(new TimeSlot(last.getStart(), mergedEnd));
            }
        }

        // Find gaps >= duration
        List<TimeSlot> freeSlots = new ArrayList<>();
        LocalDateTime cursor = range.getStart();

        for (TimeSlot busy : merged) {
            if (Duration.between(cursor, busy.getStart()).compareTo(duration) >= 0) {
                freeSlots.add(new TimeSlot(cursor, busy.getStart()));
            }
            if (busy.getEnd().isAfter(cursor)) cursor = busy.getEnd();
        }

        // Gap after last busy slot
        if (Duration.between(cursor, range.getEnd()).compareTo(duration) >= 0) {
            freeSlots.add(new TimeSlot(cursor, range.getEnd()));
        }

        return freeSlots;
    }

    //  Get Free/Busy 
    public List<TimeSlot> getFreeBusy(String userId, TimeSlot range) {
        Calendar cal = calendars.get(userId);
        if (cal == null) throw new RuntimeException("User not found");
        return cal.getBusySlots(range);
    }

    public Calendar getCalendar(String userId) { return calendars.get(userId); }
}
