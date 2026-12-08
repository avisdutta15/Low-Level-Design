package com.lld.moviebookingsystem.entities;

import com.lld.moviebookingsystem.enums.BookingStatus;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class Booking {
    private final String id;
    private final String userId;
    private final String showId;
    private final List<String> seatIds;
    private final double total;
    private final LocalDateTime bookingTime;
    private BookingStatus status;

    public Booking(String userId, String showId, List<String> seatIds, double total) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.userId = userId;
        this.showId = showId;
        this.seatIds = Collections.unmodifiableList(seatIds);
        this.total = total;
        this.bookingTime = LocalDateTime.now();
        this.status = BookingStatus.CONFIRMED;
    }

    public String getId() { return id; }
    public String getUserId() { return userId; }
    public String getShowId() { return showId; }
    public List<String> getSeatIds() { return seatIds; }
    public double getTotal() { return total; }
    public LocalDateTime getBookingTime() { return bookingTime; }
    public BookingStatus getStatus() { return status; }
    public void setStatus(BookingStatus status) { this.status = status; }
}
