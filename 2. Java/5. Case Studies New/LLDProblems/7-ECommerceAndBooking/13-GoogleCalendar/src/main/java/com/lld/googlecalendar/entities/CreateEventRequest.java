package com.lld.googlecalendar.entities;

import com.lld.googlecalendar.enums.EventVisibility;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class CreateEventRequest {
    private final String title;
    private final TimeSlot timeSlot;
    private final String organizerId;
    private final List<String> inviteeIds;
    private final String roomId;
    private final RecurrenceRule recurrence;
    private final EventVisibility visibility;

    private CreateEventRequest(String title, TimeSlot timeSlot, String organizerId,
                               List<String> inviteeIds, String roomId,
                               RecurrenceRule recurrence, EventVisibility visibility) {
        this.title = title;
        this.timeSlot = timeSlot;
        this.organizerId = organizerId;
        this.inviteeIds = inviteeIds;
        this.roomId = roomId;
        this.recurrence = recurrence;
        this.visibility = visibility;
    }

    public String getTitle() { return title; }
    public TimeSlot getTimeSlot() { return timeSlot; }
    public String getOrganizerId() { return organizerId; }
    public List<String> getInviteeIds() { return inviteeIds; }
    public String getRoomId() { return roomId; }
    public RecurrenceRule getRecurrence() { return recurrence; }
    public EventVisibility getVisibility() { return visibility; }

    public static class Builder {
        private final String title;
        private final LocalDateTime start;
        private final LocalDateTime end;
        private final String organizerId;
        private List<String> inviteeIds = new ArrayList<>();
        private String roomId;
        private RecurrenceRule recurrence;
        private EventVisibility visibility = EventVisibility.BUSY;

        public Builder(String title, LocalDateTime start, LocalDateTime end, String organizerId) {
            this.title = title;
            this.start = start;
            this.end = end;
            this.organizerId = organizerId;
        }

        public Builder withInvitees(List<String> ids) { this.inviteeIds = ids; return this; }
        public Builder withRoom(String roomId) { this.roomId = roomId; return this; }
        public Builder withRecurrence(RecurrenceRule rule) { this.recurrence = rule; return this; }
        public Builder withVisibility(EventVisibility v) { this.visibility = v; return this; }

        public CreateEventRequest build() {
            return new CreateEventRequest(title, new TimeSlot(start, end), organizerId,
                    inviteeIds, roomId, recurrence, visibility);
        }
    }
}
