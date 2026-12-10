package com.lld.courseregistrationsystem.entities;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

// Binding entity -- links a Student to a Course with a timestamp.
// Same pattern as BorrowSlip (Library), Ticket (ParkingLot), Reservation (Hotel).
// Immutable after creation.
public class Registration {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd-MMM HH:mm");

    private final String id;
    private final String studentId;
    private final String courseCode;
    private final LocalDateTime timestamp;

    public Registration(String studentId, String courseCode) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.studentId = studentId;
        this.courseCode = courseCode;
        this.timestamp = LocalDateTime.now();
    }

    public String getId() { return id; }
    public String getStudentId() { return studentId; }
    public String getCourseCode() { return courseCode; }
    public LocalDateTime getTimestamp() { return timestamp; }

    @Override
    public String toString() {
        return String.format("[%s] %s -> %s (%s)", id, studentId, courseCode, timestamp.format(FMT));
    }
}
