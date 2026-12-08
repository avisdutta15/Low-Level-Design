package com.lld.restaurantmanagementsystemv2.entities;

import com.lld.restaurantmanagementsystemv2.enums.ReservationStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public class Reservation {
    private final String id;
    private final Customer customer;
    private final Table table;
    private final LocalDateTime dateTime;
    private ReservationStatus status;

    public Reservation(Customer customer, Table table, LocalDateTime dateTime) {
        this.id = UUID.randomUUID().toString();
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
}
