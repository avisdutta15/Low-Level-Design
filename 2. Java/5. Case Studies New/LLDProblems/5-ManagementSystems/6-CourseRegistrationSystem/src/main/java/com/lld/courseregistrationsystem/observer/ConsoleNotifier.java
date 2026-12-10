package com.lld.courseregistrationsystem.observer;

import com.lld.courseregistrationsystem.enums.RegistrationEvent;

// Concrete observer -- prints registration events to console.
public class ConsoleNotifier implements RegistrationObserver {
    @Override
    public void onEvent(RegistrationEvent event, String studentName, String courseCode, String message) {
        System.out.printf("    [%s] %s - %s: %s%n", event, studentName, courseCode, message);
    }
}
