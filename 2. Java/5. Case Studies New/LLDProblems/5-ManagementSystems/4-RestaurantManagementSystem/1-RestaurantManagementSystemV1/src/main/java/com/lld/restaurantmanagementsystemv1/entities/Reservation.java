package com.lld.restaurantmanagementsystemv1.entities;

import com.lld.restaurantmanagementsystemv1.enums.ReservationStatus;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

// Links a Customer to a Table at a specific date/time.
// Same binding entity pattern as Ticket (ParkingLot), BorrowSlip (Library).
public class Reservation {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd-MMM HH:mm");

    private final String id;
    private final Customer customer;
    private final Table table;
    private final LocalDateTime dateTime;
    private ReservationStatus status;

    public Reservation(Customer customer, Table table, LocalDateTime dateTime) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.customer = customer;
        this.table = table;
        this.dateTime = dateTime;
        this.status = ReservationStatus.CONFIRMED;
    }

    public String getId() { return id; }
    public Customer getCustomer() { return customer; }
    public Table getTable() { return table; }
    public LocalDateTime getDateTime() { return dateTime; }
    public ReservationStatus getStatus() { return status; }
    public void setStatus(ReservationStatus status) { this.status = status; }

    @Override
    public String toString() {
        return String.format("[%s] %s at %s for %s (%s)",
                id, customer.getName(), table.getId(), dateTime.format(FMT), status);
    }
}
