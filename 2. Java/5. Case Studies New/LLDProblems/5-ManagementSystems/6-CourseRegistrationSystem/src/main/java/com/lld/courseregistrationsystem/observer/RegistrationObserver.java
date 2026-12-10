package com.lld.courseregistrationsystem.observer;

import com.lld.courseregistrationsystem.enums.RegistrationEvent;

// Observer interface -- notified on registration events.
public interface RegistrationObserver {
    void onEvent(RegistrationEvent event, String studentName, String courseCode, String message);
}
