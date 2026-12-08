package com.lld.meetingscheduler.observer;

import com.lld.meetingscheduler.entities.TimeSlot;
import com.lld.meetingscheduler.enums.SchedulerEvent;

import java.util.List;

public class SchedulerEventData {
    private final SchedulerEvent event;
    private final String meetingId;
    private final String roomName;
    private final String organizerName;
    private final List<String> participantNames;
    private final TimeSlot timeSlot;

    public SchedulerEventData(SchedulerEvent event, String meetingId, String roomName,
                              String organizerName, List<String> participantNames, TimeSlot timeSlot) {
        this.event = event;
        this.meetingId = meetingId;
        this.roomName = roomName;
        this.organizerName = organizerName;
        this.participantNames = participantNames;
        this.timeSlot = timeSlot;
    }

    public SchedulerEvent getEvent() { return event; }
    public String getMeetingId() { return meetingId; }
    public String getRoomName() { return roomName; }
    public String getOrganizerName() { return organizerName; }
    public List<String> getParticipantNames() { return participantNames; }
    public TimeSlot getTimeSlot() { return timeSlot; }
}
