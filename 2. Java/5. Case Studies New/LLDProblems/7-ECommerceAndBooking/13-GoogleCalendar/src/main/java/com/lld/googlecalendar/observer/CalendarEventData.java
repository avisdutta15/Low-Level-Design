package com.lld.googlecalendar.observer;

import com.lld.googlecalendar.entities.Event;
import com.lld.googlecalendar.enums.CalendarEventType;

public class CalendarEventData {
    private final CalendarEventType eventType;
    private final String message;
    private final Event event;

    public CalendarEventData(CalendarEventType eventType, String message, Event event) {
        this.eventType = eventType;
        this.message = message;
        this.event = event;
    }

    public CalendarEventType getEventType() { return eventType; }
    public String getMessage() { return message; }
    public Event getEvent() { return event; }
}
