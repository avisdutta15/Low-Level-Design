package com.lld.googlecalendar.entities;

import com.lld.googlecalendar.enums.RecurrenceType;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class RecurrenceRule {
    private final RecurrenceType type;
    private final int interval;
    private final LocalDate endDate; // nullable = infinite

    public RecurrenceRule(RecurrenceType type, int interval, LocalDate endDate) {
        this.type = type;
        this.interval = interval;
        this.endDate = endDate;
    }

    public List<TimeSlot> generateOccurrences(TimeSlot baseSlot, LocalDate rangeStart, LocalDate rangeEnd) {
        List<TimeSlot> occurrences = new ArrayList<>();
        LocalDate current = baseSlot.getStart().toLocalDate();
        Duration duration = Duration.between(baseSlot.getStart(), baseSlot.getEnd());
        LocalDate effectiveEnd = (endDate != null && endDate.isBefore(rangeEnd)) ? endDate : rangeEnd;

        while (!current.isAfter(effectiveEnd)) {
            if (!current.isBefore(rangeStart)) {
                LocalDateTime start = current.atTime(baseSlot.getStart().toLocalTime());
                LocalDateTime end = start.plus(duration);
                occurrences.add(new TimeSlot(start, end));
            }

            if (type == RecurrenceType.DAILY) current = current.plusDays(interval);
            else if (type == RecurrenceType.WEEKLY) current = current.plusWeeks(interval);
            else current = current.plusMonths(interval);
        }
        return occurrences;
    }

    public RecurrenceType getType() { return type; }
    public int getInterval() { return interval; }
    public LocalDate getEndDate() { return endDate; }
}
