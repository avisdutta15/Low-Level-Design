package com.lld.hotelmanagementsystem;

import com.lld.hotelmanagementsystem.entities.*;
import com.lld.hotelmanagementsystem.enums.*;
import com.lld.hotelmanagementsystem.observer.SMSHotelObserver;
import com.lld.hotelmanagementsystem.payment.CashPayment;
import com.lld.hotelmanagementsystem.payment.CreditCardPayment;

import java.time.LocalDate;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        HotelManagementSystem hotel = new HotelManagementSystem();

        //  Subscribe observer 
        hotel.subscribe(new SMSHotelObserver());

        //  1. Setup: Rooms 
        System.out.println("");
        System.out.println("  SETUP: Adding Rooms, Guests & Services  ");
        System.out.println("");

        hotel.addRoom(new Room("101", RoomType.STANDARD, 2000, 1));
        hotel.addRoom(new Room("201", RoomType.DELUXE, 4000, 2));
        hotel.addRoom(new Room("202", RoomType.DELUXE, 4500, 2));
        hotel.addRoom(new Room("301", RoomType.FAMILY_SUITE, 7000, 3));
        hotel.addRoom(new Room("302", RoomType.FAMILY_SUITE, 8000, 3));

        //  1. Setup: Guests 
        Guest guest1 = new Guest("G1", "Aarav Sharma", "+91-9876543210", "aarav@email.com");
        Guest guest2 = new Guest("G2", "Priya Patel", "+91-9123456789", "priya@email.com");
        hotel.addGuest(guest1);
        hotel.addGuest(guest2);

        //  1. Setup: Service Catalog 
        hotel.addService(new RoomService("SVC1", "Laundry", 200));
        hotel.addService(new RoomService("SVC2", "Minibar", 500));
        hotel.addService(new RoomService("SVC3", "Room Dining", 800));

        System.out.println("Setup complete: 5 rooms, 2 guests, 3 services.\n");

        //  2. Search Rooms 
        System.out.println("");
        System.out.println("  TEST 2: Search Rooms                    ");
        System.out.println("");

        LocalDate jan10 = LocalDate.of(2025, 1, 10);
        LocalDate jan15 = LocalDate.of(2025, 1, 15);

        List<Room> deluxeRooms = hotel.searchRooms(jan10, jan15, RoomType.DELUXE, 0);
        System.out.println("Available DELUXE rooms (Jan 10-15): " + deluxeRooms.size());
        for (Room r : deluxeRooms) {
            System.out.println("  Room " + r.getId() + " - ₹" + r.getPricePerNight() + "/night");
        }

        List<Room> budgetRooms = hotel.searchRooms(jan10, jan15, null, 4500);
        System.out.println("Available rooms under ₹4500 (Jan 10-15): " + budgetRooms.size());
        for (Room r : budgetRooms) {
            System.out.println("  Room " + r.getId() + " (" + r.getType() + ") - ₹" + r.getPricePerNight() + "/night");
        }
        System.out.println();

        //  3. Full Reservation Flow: Reserve > Check In > Add Services > Check Out 
        System.out.println("");
        System.out.println("  TEST 3: Full Reservation Flow           ");
        System.out.println("");

        Reservation res1 = hotel.makeReservation("G1", "201", jan10, jan15);
        hotel.checkIn(res1.getId());
        hotel.addServiceToReservation(res1.getId(), "SVC1"); // Laundry
        hotel.addServiceToReservation(res1.getId(), "SVC2"); // Minibar
        hotel.addServiceToReservation(res1.getId(), "SVC3"); // Room Dining
        Bill bill1 = hotel.checkOut(res1.getId(), new CreditCardPayment());
        System.out.println("Final Bill: " + bill1);
        System.out.println();

        //  4. Cancel Reservation (>24h refund scenario) 
        System.out.println("");
        System.out.println("  TEST 4: Cancel Reservation (Refund)     ");
        System.out.println("");

        // Future date (>24h away) -- should get full refund
        LocalDate futureCheckIn = LocalDate.now().plusDays(30);
        LocalDate futureCheckOut = futureCheckIn.plusDays(4);
        Reservation res2 = hotel.makeReservation("G2", "301", futureCheckIn, futureCheckOut);
        hotel.cancelReservation(res2.getId());

        // Near-date cancel -- no refund (check-in within 24 hours)
        LocalDate today = LocalDate.now();
        LocalDate dayAfter = today.plusDays(2);
        try {
            // Book a room for today (within 24h for no-refund test)
            Reservation res2b = hotel.makeReservation("G2", "101", today, dayAfter);
            hotel.cancelReservation(res2b.getId());
        } catch (Exception e) {
            System.out.println("Cancel test error: " + e.getMessage());
        }
        System.out.println();

        //  5. Housekeeping Flow 
        System.out.println("");
        System.out.println("  TEST 5: Housekeeping Flow               ");
        System.out.println("");

        // Room 201 is now in MAINTENANCE after checkout
        System.out.println("Room 201 status after checkout: MAINTENANCE");
        hotel.logHousekeeping("201", HousekeepingTask.CLEANED, "Ravi Kumar");
        hotel.logHousekeeping("201", HousekeepingTask.INSPECTED, "Sita Devi");
        hotel.markRoomClean("201");
        System.out.println();

        //  6. Double Booking Test 
        System.out.println("");
        System.out.println("  TEST 6: Double Booking (Overlap)        ");
        System.out.println("");

        LocalDate mar1 = LocalDate.of(2025, 3, 1);
        LocalDate mar5 = LocalDate.of(2025, 3, 5);
        LocalDate mar3 = LocalDate.of(2025, 3, 3);
        LocalDate mar7 = LocalDate.of(2025, 3, 7);

        Reservation res3 = hotel.makeReservation("G1", "202", mar1, mar5);
        System.out.println("First booking on room 202: SUCCESS");

        try {
            Reservation res4 = hotel.makeReservation("G2", "202", mar3, mar7);
            System.out.println("Second booking on room 202: SUCCESS (unexpected!)");
        } catch (IllegalStateException e) {
            System.out.println("Second booking on room 202: BLOCKED -- " + e.getMessage());
        }
        System.out.println();

        //  7. Invalid Transition Test 
        System.out.println("");
        System.out.println("  TEST 7: Invalid State Transitions       ");
        System.out.println("");

        // Try to check in on the cancelled reservation (res2)
        try {
            hotel.checkIn(res2.getId());
            System.out.println("Check-in on cancelled: SUCCESS (unexpected!)");
        } catch (IllegalStateException e) {
            System.out.println("Check-in on cancelled reservation: BLOCKED -- " + e.getMessage());
        }

        // Try to check out without checking in
        try {
            hotel.checkOut(res3.getId(), new CashPayment());
            System.out.println("Check-out without check-in: SUCCESS (unexpected!)");
        } catch (IllegalStateException e) {
            System.out.println("Check-out without check-in: BLOCKED -- " + e.getMessage());
        }
        System.out.println();

        //  8. Guest Reservation History 
        System.out.println("");
        System.out.println("  TEST 8: Guest Reservation History       ");
        System.out.println("");

        List<Reservation> g1History = hotel.getReservationsForGuest("G1");
        System.out.println("Guest " + guest1.getName() + " has " + g1History.size() + " reservation(s):");
        for (Reservation r : g1History) {
            System.out.println("  Reservation " + r.getId() + " | Room " + r.getRoom().getId()
                    + " | " + r.getCheckIn() + " to " + r.getCheckOut() + " | Status: " + r.getStatus());
        }

        List<Reservation> g2History = hotel.getReservationsForGuest("G2");
        System.out.println("Guest " + guest2.getName() + " has " + g2History.size() + " reservation(s):");
        for (Reservation r : g2History) {
            System.out.println("  Reservation " + r.getId() + " | Room " + r.getRoom().getId()
                    + " | " + r.getCheckIn() + " to " + r.getCheckOut() + " | Status: " + r.getStatus());
        }

        System.out.println("\n");
        System.out.println("  ALL TESTS COMPLETED                     ");
        System.out.println("");
    }
}
