package com.lld.courseregistrationsystem.entities;

import java.util.concurrent.atomic.AtomicInteger;

// A course with enrollment capacity tracked via AtomicInteger for lock-free CAS registration.
// tryEnroll() uses a CAS loop -- only one thread wins the last seat.
// dropEnrollment() atomically increments (releases a seat).
public class Course {
    private final String code;
    private final String name;
    private final String instructor;
    private final int maxCapacity;

    // Available seats starts at maxCapacity. Decremented on enroll, incremented on drop.
    // AtomicInteger enables lock-free concurrent enrollment -- same pattern as
    // Book.availableCopies (Library) and StockEntry.quantity (Inventory).
    private final AtomicInteger availableSeats;

    public Course(String code, String name, String instructor, int maxCapacity) {
        this.code = code;
        this.name = name;
        this.instructor = instructor;
        this.maxCapacity = maxCapacity;
        this.availableSeats = new AtomicInteger(maxCapacity);
    }

    // CAS loop: decrement if > 0, return true; else false (course full).
    // Two threads racing for the last seat: only one wins the CAS.
    public boolean tryEnroll() {
        while (true) {
            int current = availableSeats.get();
            if (current <= 0) return false;  // no seats left
            if (availableSeats.compareAndSet(current, current - 1)) {
                return true;  // won the seat
            }
            // CAS failed: another thread enrolled. Retry with fresh value.
        }
    }

    // Atomic increment -- release a seat when a student drops.
    public void dropEnrollment() {
        availableSeats.incrementAndGet();
    }

    public boolean isFull() { return availableSeats.get() <= 0; }
    public int getAvailableSeats() { return availableSeats.get(); }
    public int getEnrolledCount() { return maxCapacity - availableSeats.get(); }

    public String getCode() { return code; }
    public String getName() { return name; }
    public String getInstructor() { return instructor; }
    public int getMaxCapacity() { return maxCapacity; }

    @Override
    public String toString() {
        return String.format("%s: %s (by %s) [%d/%d enrolled]",
                code, name, instructor, getEnrolledCount(), maxCapacity);
    }
}
