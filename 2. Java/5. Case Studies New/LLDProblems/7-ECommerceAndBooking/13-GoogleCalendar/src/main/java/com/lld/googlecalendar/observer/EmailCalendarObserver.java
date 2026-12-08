package com.lld.googlecalendar.observer;

public class EmailCalendarObserver implements CalendarObserver {
    @Override
    public void onEvent(CalendarEventData data) {
        System.out.println("[Email] " + data.getEventType() + " | " + data.getMessage());
    }
}
