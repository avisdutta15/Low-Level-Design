package com.lld.meetingscheduler.entities;

import com.lld.meetingscheduler.enums.Feature;
import com.lld.meetingscheduler.enums.SchedulerEvent;
import com.lld.meetingscheduler.filter.RoomFilter;
import com.lld.meetingscheduler.observer.*;

import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

public class MeetingScheduler {
    private final ConcurrentHashMap<String, Room> rooms = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, User> users = new ConcurrentHashMap<>();
    private final CopyOnWriteArrayList<Meeting> meetingHistory = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<SchedulerObserver> observers = new CopyOnWriteArrayList<>();

    //  Setup 
    public void addRoom(Room room) { rooms.put(room.getId(), room); }
    public void addUser(User user) { users.put(user.getId(), user); }

    //  Book Meeting 
    public Meeting bookMeeting(BookingRequest request) {
        Room room = rooms.get(request.getRoomId());
        if (room == null) throw new RuntimeException("Room not found: " + request.getRoomId());

        User organizer = users.get(request.getOrganizerId());
        if (organizer == null) throw new RuntimeException("Organizer not found: " + request.getOrganizerId());

        // Validate room has required features
        if (!room.hasFeatures(request.getRequiredFeatures()))
            throw new RuntimeException("Room " + room.getName() + " missing features: " + request.getRequiredFeatures());

        // Resolve participants
        List<User> participants = new ArrayList<>();
        for (String id : request.getParticipantIds()) {
            User u = users.get(id);
            if (u == null) throw new RuntimeException("User not found: " + id);
            participants.add(u);
        }

        Meeting meeting = new Meeting(room, request.getTimeSlot(), organizer, participants);
        if (!room.book(meeting))
            throw new RuntimeException("Room " + room.getName() + " not available for " + request.getTimeSlot());

        meetingHistory.add(meeting);

        // Notify
        List<String> names = getNames(participants);
        notifyObservers(new SchedulerEventData(SchedulerEvent.MEETING_BOOKED, meeting.getId(),
                room.getName(), organizer.getName(), names, request.getTimeSlot()));

        return meeting;
    }

    //  Auto-find and book 
    public Meeting autoBook(TimeSlot timeSlot, int minCapacity, Set<Feature> requiredFeatures,
                            String organizerId, List<String> participantIds) {
        List<Room> available = getAvailableRooms(timeSlot, minCapacity, requiredFeatures);
        if (available.isEmpty()) throw new RuntimeException("No rooms available matching requirements");

        // Try each available room -- first one that books successfully wins
        for (Room room : available) {
            try {
                BookingRequest request = new BookingRequest.Builder(
                        room.getId(), timeSlot.getStart(), timeSlot.getEnd(),
                        organizerId, participantIds).build();
                return bookMeeting(request);
            } catch (RuntimeException e) {
                // Room got taken between query and book -- try next
            }
        }
        throw new RuntimeException("All matching rooms got booked by the time we tried");
    }
    //  Cancel Meeting 
    public void cancelMeeting(String meetingId) {
        Meeting meeting = meetingHistory.stream()
                .filter(m -> m.getId().equals(meetingId))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Meeting not found: " + meetingId));

        boolean removed = meeting.getRoom().cancel(meetingId);
        if (!removed) throw new RuntimeException("Meeting not found in room");

        List<String> names = getNames(meeting.getParticipants());
        notifyObservers(new SchedulerEventData(SchedulerEvent.MEETING_CANCELLED, meetingId,
                meeting.getRoom().getName(), meeting.getOrganizer().getName(), names, meeting.getTimeSlot()));
    }

    //  Available Rooms (inline filter) 
    public List<Room> getAvailableRooms(TimeSlot timeSlot, int minCapacity, Set<Feature> requiredFeatures) {
        return rooms.values().stream()
                .filter(r -> r.isAvailable(timeSlot))
                .filter(r -> r.getCapacity() >= minCapacity)
                .filter(r -> r.hasFeatures(requiredFeatures))
                .collect(Collectors.toList());
    }

    //  Available Rooms (composite filter -- extensible) 
    public List<Room> getAvailableRooms(RoomFilter filter) {
        return filter.filter(new ArrayList<>(rooms.values()));
    }

    //  Modify Meeting (cancel old + book new, rollback if fails) 
    public Meeting modifyMeeting(String meetingId, BookingRequest newRequest) {
        // Find existing meeting
        Meeting existing = null;
        for (Meeting m : meetingHistory) {
            if (m.getId().equals(meetingId)) {
                existing = m;
                break;
            }
        }
        if (existing == null) throw new RuntimeException("Meeting not found: " + meetingId);

        // Cancel old
        Room oldRoom = existing.getRoom();
        oldRoom.cancel(meetingId);
        meetingHistory.remove(existing);

        // Book new
        try {
            return bookMeeting(newRequest);
        } catch (RuntimeException e) {
            // Rollback -- re-book old meeting
            oldRoom.book(existing);
            meetingHistory.add(existing);
            throw new RuntimeException("Modify failed, original preserved: " + e.getMessage());
        }
    }

    public List<Meeting> getMeetingHistory() { return Collections.unmodifiableList(meetingHistory); }

    //  Observer 
    public void subscribe(SchedulerObserver o) { observers.add(o); }
    public void unsubscribe(SchedulerObserver o) { observers.remove(o); }

    private void notifyObservers(SchedulerEventData data) {
        for (SchedulerObserver o : observers) o.onEvent(data);
    }

    private List<String> getNames(List<User> users) {
        List<String> names = new ArrayList<>();
        for (User u : users) {
            names.add(u.getName());
        }
        return names;
    }
}
