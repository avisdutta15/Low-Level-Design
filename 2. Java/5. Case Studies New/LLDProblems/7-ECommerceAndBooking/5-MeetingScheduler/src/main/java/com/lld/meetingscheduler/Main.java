package com.lld.meetingscheduler;

import com.lld.meetingscheduler.entities.*;
import com.lld.meetingscheduler.enums.Feature;
import com.lld.meetingscheduler.observer.EmailNotificationObserver;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        MeetingScheduler scheduler = new MeetingScheduler();
        scheduler.subscribe(new EmailNotificationObserver());

        // Build rooms with features
        Room huddle = new RoomBuilder("R1", "Huddle Room", 4)
                .withTV().withWhiteboard().build();
        Room board = new RoomBuilder("R2", "Board Room", 20)
                .withTV().withProjector().withAC().build();
        Room small = new RoomBuilder("R3", "Small Room", 2).build();

        scheduler.addRoom(huddle);
        scheduler.addRoom(board);
        scheduler.addRoom(small);

        // Users
        scheduler.addUser(new User("alice", "Alice", "alice@co.com"));
        scheduler.addUser(new User("bob", "Bob", "bob@co.com"));
        scheduler.addUser(new User("charlie", "Charlie", "charlie@co.com"));
        scheduler.addUser(new User("diana", "Diana", "diana@co.com"));

        LocalDateTime today = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);

        // --- Test 1: Book with features ---
        System.out.println("=== Test 1: Book with features ===\n");
        BookingRequest req1 = new BookingRequest.Builder(
                "R1", today.plusHours(9), today.plusHours(10),
                "alice", List.of("bob", "charlie"))
                .withTV().withWhiteboard().build();
        Meeting m1 = scheduler.bookMeeting(req1);
        System.out.println("Booked: " + m1.getId() + "\n");

        // --- Test 2: Double booking -- same room, overlapping time ---
        System.out.println("=== Test 2: Double booking (should fail) ===\n");
        try {
            BookingRequest req2 = new BookingRequest.Builder(
                    "R1", today.plusHours(9).plusMinutes(30), today.plusHours(10).plusMinutes(30),
                    "diana", List.of("bob"))
                    .build();
            scheduler.bookMeeting(req2);
        } catch (RuntimeException e) {
            System.out.println("Expected: " + e.getMessage() + "\n");
        }

        // --- Test 3: Same room, non-overlapping time ---
        System.out.println("=== Test 3: Same room, different time ===\n");
        BookingRequest req3 = new BookingRequest.Builder(
                "R1", today.plusHours(10), today.plusHours(11),
                "diana", List.of("alice"))
                .build();
        scheduler.bookMeeting(req3);

        // --- Test 4: Missing feature ---
        System.out.println("\n=== Test 4: Missing feature (should fail) ===\n");
        try {
            BookingRequest req4 = new BookingRequest.Builder(
                    "R3", today.plusHours(14), today.plusHours(15),
                    "bob", List.of("alice"))
                    .withProjector().build(); // R3 has no features
            scheduler.bookMeeting(req4);
        } catch (RuntimeException e) {
            System.out.println("Expected: " + e.getMessage() + "\n");
        }

        // --- Test 5: Available rooms ---
        System.out.println("=== Test 5: Available rooms for 9:00-10:00 (capacity >= 2) ===\n");
        TimeSlot querySlot = new TimeSlot(today.plusHours(9), today.plusHours(10));
        List<Room> available = scheduler.getAvailableRooms(querySlot, 2, Set.of());
        System.out.println("Available: " + available.size() + " room(s)");
        available.forEach(r -> System.out.println("  " + r.getName() + " (cap=" + r.getCapacity() + ", features=" + r.getFeatures() + ")"));

        // --- Test 6: Available rooms with feature filter ---
        System.out.println("\n=== Test 6: Available rooms with TV + AC ===\n");
        List<Room> withTvAc = scheduler.getAvailableRooms(querySlot, 2, Set.of(Feature.TV, Feature.AC));
        System.out.println("Available with TV+AC: " + withTvAc.size() + " room(s)");
        withTvAc.forEach(r -> System.out.println("  " + r.getName()));

        // --- Test 7: Cancel meeting ---
        System.out.println("\n=== Test 7: Cancel meeting ===\n");
        scheduler.cancelMeeting(m1.getId());
        List<Room> afterCancel = scheduler.getAvailableRooms(querySlot, 2, Set.of());
        System.out.println("Available after cancel: " + afterCancel.size() + " room(s)");

        // --- Test 8: Concurrent bookings -- race condition ---
        System.out.println("\n=== Test 8: Concurrent bookings (5 threads, 1 room, same slot) ===\n");
        TimeSlot raceSlot = new TimeSlot(today.plusHours(15), today.plusHours(16));
        ExecutorService executor = Executors.newFixedThreadPool(5);
        String[] bookers = {"alice", "bob", "charlie", "diana", "alice"};

        for (int i = 0; i < 5; i++) {
            int idx = i;
            executor.submit(() -> {
                try {
                    BookingRequest raceReq = new BookingRequest.Builder(
                            "R2", raceSlot.getStart(), raceSlot.getEnd(),
                            bookers[idx], List.of("bob"))
                            .build();
                    Meeting m = scheduler.bookMeeting(raceReq);
                    System.out.println("[Thread-" + (idx + 1) + "] " + bookers[idx] + " booked successfully");
                } catch (RuntimeException e) {
                    System.out.println("[Thread-" + (idx + 1) + "] " + bookers[idx] + " failed: " + e.getMessage());
                }
            });
        }
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);
        System.out.println("Only 1 thread should have succeeded above");

        // --- Meeting history ---
        System.out.println("\n=== Meeting History ===\n");
        scheduler.getMeetingHistory().forEach(m ->
                System.out.println("  " + m.getRoom().getName() + " | " + m.getTimeSlot() +
                        " | Organizer: " + m.getOrganizer().getName()));
    }
}
