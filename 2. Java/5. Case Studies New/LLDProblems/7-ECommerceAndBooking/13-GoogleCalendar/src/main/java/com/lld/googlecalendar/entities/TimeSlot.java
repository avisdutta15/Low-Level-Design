package com.lld.googlecalendar.entities;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class TimeSlot {
    private final LocalDateTime start;
    private final LocalDateTime end;

    public TimeSlot(LocalDateTime start, LocalDateTime end) {
        if (!end.isAfter(start)) throw new RuntimeException("End must be after start");
        this.start = start;
        this.end = end;
    }

    public boolean overlaps(TimeSlot other) {
        LocalDateTime maxStart = this.start.isAfter(other.start) ? this.start : other.start;
        LocalDateTime minEnd = this.end.isBefore(other.end) ? this.end : other.end;
        return maxStart.isBefore(minEnd);
    }

    public LocalDateTime getStart() { return start; }
    public LocalDateTime getEnd() { return end; }

    @Override
    public String toString() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM dd HH:mm");
        return start.format(fmt) + " - " + end.format(fmt);
    }
}
