package com.lld.googlecalendar;

import com.lld.googlecalendar.entities.*;
import com.lld.googlecalendar.enums.*;
import com.lld.googlecalendar.observer.EmailCalendarObserver;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        CalendarSystem system = new CalendarSystem();
        system.subscribe(new EmailCalendarObserver());

        // Users (each gets a personal calendar automatically)
        system.addUser(new User("alice", "Alice", "alice@co.com"));
        system.addUser(new User("bob", "Bob", "bob@co.com"));
        system.addUser(new User("charlie", "Charlie", "charlie@co.com"));

        LocalDateTime today = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);

        // --- Test 1: Personal event (no invitees) ---
        System.out.println("\n=== Personal Event ===\n");
        Event lunch = system.createEvent(new CreateEventRequest.Builder(
                "Lunch Break", today.plusHours(12), today.plusHours(13), "alice")
                .withVisibility(EventVisibility.BUSY)
                .build());
        System.out.println("Created: " + lunch.getTitle());

        // --- Test 2: Meeting with invitees ---
        System.out.println("\n=== Meeting with Invitees ===\n");
        Event standup = system.createEvent(new CreateEventRequest.Builder(
                "Team Standup", today.plusHours(9), today.plusHours(9).plusMinutes(30), "alice")
                .withInvitees(List.of("bob", "charlie"))
                .build());
        System.out.println("Created: " + standup.getTitle());
        System.out.println("Alice events: " + system.getCalendar("alice").getEvents().size());
        System.out.println("Bob events: " + system.getCalendar("bob").getEvents().size());
        System.out.println("Charlie events: " + system.getCalendar("charlie").getEvents().size());

        // --- Test 3: Conflict on organizer's calendar ---
        System.out.println("\n=== Organizer Conflict ===\n");
        try {
            system.createEvent(new CreateEventRequest.Builder(
                    "Conflicting Event", today.plusHours(9), today.plusHours(10), "alice")
                    .build());
        } catch (RuntimeException e) {
            System.out.println("Expected: " + e.getMessage());
        }

        // --- Test 4: RSVP ---
        System.out.println("\n=== RSVP ===\n");
        system.respondToInvite(standup.getId(), "bob", RSVPStatus.ACCEPTED);
        System.out.println("Bob RSVP: ACCEPTED");

        system.respondToInvite(standup.getId(), "charlie", RSVPStatus.DECLINED);
        System.out.println("Charlie RSVP: DECLINED");
        System.out.println("Charlie events after decline: " + system.getCalendar("charlie").getEvents().size());

        // --- Test 5: FREE event (no conflict) ---
        System.out.println("\n=== FREE Event (no conflict) ===\n");
        Event freeEvent = system.createEvent(new CreateEventRequest.Builder(
                "Optional Training", today.plusHours(9), today.plusHours(10), "alice")
                .withVisibility(EventVisibility.FREE)
                .build());
        System.out.println("Created FREE event during busy slot: " + freeEvent.getTitle());
        System.out.println("Alice events: " + system.getCalendar("alice").getEvents().size());

        // --- Test 6: Find free slots ---
        System.out.println("\n=== Find Free Slots (Alice + Bob, 8:00-18:00, 1 hour) ===\n");
        TimeSlot workday = new TimeSlot(today.plusHours(8), today.plusHours(18));
        List<TimeSlot> freeSlots = system.findFreeSlots(
                List.of("alice", "bob"), workday, Duration.ofHours(1));
        System.out.println("Free slots (" + freeSlots.size() + "):");
        for (TimeSlot slot : freeSlots) {
            System.out.println("  " + slot);
        }

        // --- Test 7: Cancel event ---
        System.out.println("\n=== Cancel Event ===\n");
        System.out.println("Alice events before cancel: " + system.getCalendar("alice").getEvents().size());
        System.out.println("Bob events before cancel: " + system.getCalendar("bob").getEvents().size());
        system.cancelEvent(standup.getId(), "alice");
        System.out.println("Alice events after cancel: " + system.getCalendar("alice").getEvents().size());
        System.out.println("Bob events after cancel: " + system.getCalendar("bob").getEvents().size());

        // --- Test 8: Non-organizer can't cancel ---
        System.out.println("\n=== Non-organizer Cancel ===\n");
        try {
            system.cancelEvent(lunch.getId(), "bob");
        } catch (RuntimeException e) {
            System.out.println("Expected: " + e.getMessage());
        }

        // --- Test 9: Recurring event ---
        System.out.println("\n=== Recurring Event ===\n");
        RecurrenceRule weeklyRule = new RecurrenceRule(
                RecurrenceType.WEEKLY, 1, today.toLocalDate().plusWeeks(4));
        Event weeklyStandup = system.createEvent(new CreateEventRequest.Builder(
                "Weekly Standup", today.plusHours(10), today.plusHours(10).plusMinutes(30), "bob")
                .withInvitees(List.of("alice"))
                .withRecurrence(weeklyRule)
                .build());
        System.out.println("Created recurring: " + weeklyStandup.getTitle());

        List<TimeSlot> occurrences = weeklyRule.generateOccurrences(
                weeklyStandup.getTimeSlot(),
                today.toLocalDate(),
                today.toLocalDate().plusWeeks(4));
        System.out.println("Occurrences (" + occurrences.size() + "):");
        for (TimeSlot occ : occurrences) {
            System.out.println("  " + occ);
        }

        // --- Test 10: Free/busy for a single user ---
        System.out.println("\n=== Alice's Busy Slots (8:00-18:00) ===\n");
        List<TimeSlot> aliceBusy = system.getFreeBusy("alice", workday);
        System.out.println("Busy slots (" + aliceBusy.size() + "):");
        for (TimeSlot slot : aliceBusy) {
            System.out.println("  " + slot);
        }
    }
}
