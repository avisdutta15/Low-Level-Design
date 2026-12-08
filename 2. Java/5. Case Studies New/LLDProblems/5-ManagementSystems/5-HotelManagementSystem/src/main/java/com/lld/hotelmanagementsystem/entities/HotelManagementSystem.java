package com.lld.hotelmanagementsystem.entities;

import com.lld.hotelmanagementsystem.enums.HousekeepingTask;
import com.lld.hotelmanagementsystem.enums.ReservationStatus;
import com.lld.hotelmanagementsystem.enums.RoomStatus;
import com.lld.hotelmanagementsystem.enums.RoomType;
import com.lld.hotelmanagementsystem.observer.HotelNotification;
import com.lld.hotelmanagementsystem.observer.HotelObserver;
import com.lld.hotelmanagementsystem.payment.PaymentModeStrategy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

public class HotelManagementSystem {
    private final ConcurrentHashMap<String, Room> rooms = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Guest> guests = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Reservation> reservations = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, RoomService> serviceCatalog = new ConcurrentHashMap<>();
    private final CopyOnWriteArrayList<HousekeepingLog> housekeepingLogs = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<HotelObserver> observers = new CopyOnWriteArrayList<>();

    public void addRoom(Room room) {
        rooms.put(room.getId(), room);
    }

    public void addGuest(Guest guest) {
        guests.put(guest.getId(), guest);
    }

    public void addService(RoomService service) {
        serviceCatalog.put(service.getId(), service);
    }

    public void subscribe(HotelObserver observer) {
        observers.add(observer);
    }

    public List<Room> searchRooms(LocalDate checkIn, LocalDate checkOut, RoomType type, double maxPrice) {
        List<Room> result = new ArrayList<>();
        for (Room room : rooms.values()) {
            if (type != null && room.getType() != type) continue;
            if (maxPrice > 0 && room.getPricePerNight() > maxPrice) continue;
            if (room.isAvailable(checkIn, checkOut)) {
                result.add(room);
            }
        }
        return result;
    }

    public Reservation makeReservation(String guestId, String roomId, LocalDate checkIn, LocalDate checkOut) {
        Guest guest = guests.get(guestId);
        if (guest == null) throw new IllegalArgumentException("Guest not found: " + guestId);

        Room room = rooms.get(roomId);
        if (room == null) throw new IllegalArgumentException("Room not found: " + roomId);

        if (!checkOut.isAfter(checkIn)) {
            throw new IllegalArgumentException("Check-out date must be after check-in date.");
        }

        Reservation reservation = new Reservation(guest, room, checkIn, checkOut);
        boolean booked = room.book(reservation);
        if (!booked) {
            throw new IllegalStateException("[Book] Room " + roomId + " is not available for the requested dates.");
        }

        reservations.put(reservation.getId(), reservation);
        guest.getReservationIds().add(reservation.getId());

        // If room has no CHECKED_IN reservations, mark as RESERVED
        boolean hasCheckedIn = room.getReservations().stream()
                .anyMatch(r -> r.getStatus() == ReservationStatus.CHECKED_IN);
        if (!hasCheckedIn) {
            room.setStatus(RoomStatus.RESERVED);
        }

        System.out.println("[Book] Reservation " + reservation.getId() + " confirmed for guest " + guest.getName()
                + " in room " + roomId + " (" + checkIn + " to " + checkOut + ")");
        notify("RESERVATION_CONFIRMED", "Reservation " + reservation.getId() + " confirmed for " + guest.getName());
        return reservation;
    }

    public void cancelReservation(String reservationId) {
        Reservation reservation = reservations.get(reservationId);
        if (reservation == null) throw new IllegalArgumentException("Reservation not found: " + reservationId);

        reservation.transition(ReservationStatus.CONFIRMED, ReservationStatus.CANCELLED);
        reservation.getRoom().cancel(reservationId);

        long hoursUntilCheckIn = ChronoUnit.HOURS.between(LocalDateTime.now(), reservation.getCheckIn().atStartOfDay());
        String refundPolicy = hoursUntilCheckIn >= 24 ? "Full refund" : "No refund";
        System.out.println("[Cancel] Reservation " + reservationId + " cancelled. Policy: " + refundPolicy);

        // If room has no active reservations, mark as AVAILABLE
        boolean hasActive = reservation.getRoom().getReservations().stream()
                .anyMatch(r -> r.getStatus() == ReservationStatus.CONFIRMED || r.getStatus() == ReservationStatus.CHECKED_IN);
        if (!hasActive) {
            reservation.getRoom().setStatus(RoomStatus.AVAILABLE);
        }

        notify("RESERVATION_CANCELLED", "Reservation " + reservationId + " cancelled. " + refundPolicy);
    }

    public void checkIn(String reservationId) {
        Reservation reservation = reservations.get(reservationId);
        if (reservation == null) throw new IllegalArgumentException("Reservation not found: " + reservationId);

        reservation.transition(ReservationStatus.CONFIRMED, ReservationStatus.CHECKED_IN);
        reservation.getRoom().setStatus(RoomStatus.OCCUPIED);

        System.out.println("[CheckIn] Guest " + reservation.getGuest().getName() + " checked into room "
                + reservation.getRoom().getId());
        notify("CHECKED_IN", "Guest " + reservation.getGuest().getName() + " checked into room " + reservation.getRoom().getId());
    }

    public Bill checkOut(String reservationId, PaymentModeStrategy paymentMode) {
        Reservation reservation = reservations.get(reservationId);
        if (reservation == null) throw new IllegalArgumentException("Reservation not found: " + reservationId);

        reservation.transition(ReservationStatus.CHECKED_IN, ReservationStatus.CHECKED_OUT);

        double roomCost = reservation.getNights() * reservation.getRoom().getPricePerNight();
        double servicesCost = reservation.getServices().stream()
                .mapToDouble(s -> s.getPrice())
                .sum();

        Bill bill = new Bill(roomCost, servicesCost);
        paymentMode.pay(bill.getTotal());

        reservation.getRoom().setStatus(RoomStatus.MAINTENANCE);

        System.out.println("[CheckOut] Guest " + reservation.getGuest().getName() + " checked out of room "
                + reservation.getRoom().getId() + ". " + bill);
        notify("CHECKED_OUT", "Guest " + reservation.getGuest().getName() + " checked out. " + bill);
        return bill;
    }

    public void addServiceToReservation(String reservationId, String serviceId) {
        Reservation reservation = reservations.get(reservationId);
        if (reservation == null) throw new IllegalArgumentException("Reservation not found: " + reservationId);
        if (reservation.getStatus() != ReservationStatus.CHECKED_IN) {
            throw new IllegalStateException("Services can only be added to CHECKED_IN reservations. Current: " + reservation.getStatus());
        }

        RoomService service = serviceCatalog.get(serviceId);
        if (service == null) throw new IllegalArgumentException("Service not found: " + serviceId);

        reservation.addService(service);
        System.out.println("[Book] Service '" + service.getName() + "' (₹" + service.getPrice()
                + ") added to reservation " + reservationId);
    }

    public void logHousekeeping(String roomId, HousekeepingTask task, String staffName) {
        if (!rooms.containsKey(roomId)) throw new IllegalArgumentException("Room not found: " + roomId);
        HousekeepingLog log = new HousekeepingLog(roomId, task, staffName);
        housekeepingLogs.add(log);
        System.out.println("[Housekeeping] " + log);
    }

    public void markRoomClean(String roomId) {
        Room room = rooms.get(roomId);
        if (room == null) throw new IllegalArgumentException("Room not found: " + roomId);
        if (room.getStatus() != RoomStatus.MAINTENANCE) {
            throw new IllegalStateException("Room " + roomId + " is not in MAINTENANCE status. Current: " + room.getStatus());
        }
        room.setStatus(RoomStatus.AVAILABLE);
        System.out.println("[Housekeeping] Room " + roomId + " is now AVAILABLE.");
    }

    public List<Reservation> getReservationsForGuest(String guestId) {
        Guest guest = guests.get(guestId);
        if (guest == null) throw new IllegalArgumentException("Guest not found: " + guestId);
        return guest.getReservationIds().stream()
                .map(id -> reservations.get(id))
                .filter(r -> r != null)
                .collect(Collectors.toList());
    }

    private void notify(String type, String message) {
        HotelNotification notification = new HotelNotification(type, message);
        for (HotelObserver observer : observers) {
            observer.onEvent(notification);
        }
    }
}
