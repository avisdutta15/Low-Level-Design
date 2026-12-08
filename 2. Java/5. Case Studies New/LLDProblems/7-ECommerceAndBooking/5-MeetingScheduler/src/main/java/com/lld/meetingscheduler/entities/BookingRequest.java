package com.lld.meetingscheduler.entities;

import com.lld.meetingscheduler.enums.Feature;

import java.time.LocalDateTime;
import java.util.*;

public class BookingRequest {
    private final String roomId;
    private final TimeSlot timeSlot;
    private final String organizerId;
    private final List<String> participantIds;
    private final Set<Feature> requiredFeatures;

    private BookingRequest(String roomId, TimeSlot timeSlot, String organizerId,
                           List<String> participantIds, Set<Feature> requiredFeatures) {
        this.roomId = roomId;
        this.timeSlot = timeSlot;
        this.organizerId = organizerId;
        this.participantIds = participantIds;
        this.requiredFeatures = requiredFeatures;
    }

    public String getRoomId() { return roomId; }
    public TimeSlot getTimeSlot() { return timeSlot; }
    public String getOrganizerId() { return organizerId; }
    public List<String> getParticipantIds() { return participantIds; }
    public Set<Feature> getRequiredFeatures() { return requiredFeatures; }

    public static class Builder {
        private final String roomId;
        private final LocalDateTime start;
        private final LocalDateTime end;
        private final String organizerId;
        private final List<String> participantIds;
        private final Set<Feature> requiredFeatures = new HashSet<>();

        public Builder(String roomId, LocalDateTime start, LocalDateTime end,
                       String organizerId, List<String> participantIds) {
            this.roomId = roomId;
            this.start = start;
            this.end = end;
            this.organizerId = organizerId;
            this.participantIds = participantIds;
        }

        public Builder withTV() { requiredFeatures.add(Feature.TV); return this; }
        public Builder withWhiteboard() { requiredFeatures.add(Feature.WHITEBOARD); return this; }
        public Builder withAC() { requiredFeatures.add(Feature.AC); return this; }
        public Builder withProjector() { requiredFeatures.add(Feature.PROJECTOR); return this; }

        public BookingRequest build() {
            return new BookingRequest(roomId, new TimeSlot(start, end), organizerId, participantIds, requiredFeatures);
        }
    }
}
