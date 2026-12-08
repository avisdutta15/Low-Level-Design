package com.lld.hotelmanagementsystem.entities;

import com.lld.hotelmanagementsystem.enums.ReservationStatus;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Reservation {
    private final String id;
    private final Guest guest;
    private final Room room;
    private final LocalDate checkIn;
    private final LocalDate checkOut;
    private ReservationStatus status;
    private final List<RoomService> services = new ArrayList<>();

    public Reservation(Guest guest, Room room, LocalDate checkIn, LocalDate checkOut) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.guest = guest;
        this.room = room;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.status = ReservationStatus.CONFIRMED;
    }

    public void addService(RoomService service) {
        services.add(service);
    }

    public long getNights() {
        return ChronoUnit.DAYS.between(checkIn, checkOut);
    }

    public synchronized void transition(ReservationStatus expected, ReservationStatus next) {
        if (this.status != expected) {
            throw new IllegalStateException(
                "Cannot transition from " + this.status + " to " + next + ". Expected: " + expected);
        }
        this.status = next;
    }

    public String getId() { return id; }
    public Guest getGuest() { return guest; }
    public Room getRoom() { return room; }
    public LocalDate getCheckIn() { return checkIn; }
    public LocalDate getCheckOut() { return checkOut; }
    public ReservationStatus getStatus() { return status; }
    public List<RoomService> getServices() { return services; }
}
