package com.lld.meetingscheduler.observer;

import com.lld.meetingscheduler.enums.SchedulerEvent;

public class EmailNotificationObserver implements SchedulerObserver {
    @Override
    public void onEvent(SchedulerEventData data) {
        String action = data.getEvent() == SchedulerEvent.MEETING_BOOKED ? "Booked" : "Cancelled";
        System.out.println("[Email] " + action + " | Room: " + data.getRoomName() +
                " | " + data.getTimeSlot() + " | Organizer: " + data.getOrganizerName() +
                " | Participants: " + data.getParticipantNames());
    }
}
