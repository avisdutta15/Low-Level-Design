package com.lld.hotelmanagementsystem.entities;

import com.lld.hotelmanagementsystem.enums.ReservationStatus;
import com.lld.hotelmanagementsystem.enums.RoomStatus;
import com.lld.hotelmanagementsystem.enums.RoomType;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Room {
    private final String id;
    private final RoomType type;
    private final double pricePerNight;
    private final int floor;
    private volatile RoomStatus status;
    private final List<Reservation> reservations = new ArrayList<>();
    private final Object lock = new Object();

    public Room(String id, RoomType type, double pricePerNight, int floor) {
        this.id = id;
        this.type = type;
        this.pricePerNight = pricePerNight;
        this.floor = floor;
        this.status = RoomStatus.AVAILABLE;
    }

    public boolean isAvailable(LocalDate checkIn, LocalDate checkOut) {
        synchronized (lock) {
            for (Reservation r : reservations) {
                if (r.getStatus() == ReservationStatus.CONFIRMED || r.getStatus() == ReservationStatus.CHECKED_IN) {
                    LocalDate maxStart = checkIn.isAfter(r.getCheckIn()) ? checkIn : r.getCheckIn();
                    LocalDate minEnd = checkOut.isBefore(r.getCheckOut()) ? checkOut : r.getCheckOut();
                    if (maxStart.isBefore(minEnd)) {
                        return false;
                    }
                }
            }
            return true;
        }
    }

    public boolean book(Reservation reservation) {
        synchronized (lock) {
            // Inline availability check (no re-lock)
            for (Reservation r : reservations) {
                if (r.getStatus() == ReservationStatus.CONFIRMED || r.getStatus() == ReservationStatus.CHECKED_IN) {
                    LocalDate maxStart = reservation.getCheckIn().isAfter(r.getCheckIn()) ? reservation.getCheckIn() : r.getCheckIn();
                    LocalDate minEnd = reservation.getCheckOut().isBefore(r.getCheckOut()) ? reservation.getCheckOut() : r.getCheckOut();
                    if (maxStart.isBefore(minEnd)) {
                        return false;
                    }
                }
            }
            reservations.add(reservation);
            return true;
        }
    }

    public boolean cancel(String reservationId) {
        synchronized (lock) {
            return reservations.removeIf(r -> r.getId().equals(reservationId));
        }
    }

    public List<Reservation> getReservations() {
        synchronized (lock) {
            return new ArrayList<>(reservations);
        }
    }

    public String getId() { return id; }
    public RoomType getType() { return type; }
    public double getPricePerNight() { return pricePerNight; }
    public int getFloor() { return floor; }
    public RoomStatus getStatus() { return status; }
    public void setStatus(RoomStatus status) { this.status = status; }
}
