package com.lld.hotelmanagementsystem.entities;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class Guest {
    private final String id;
    private final String name;
    private final String phone;
    private final String email;
    private final List<String> reservationIds = new CopyOnWriteArrayList<>();

    public Guest(String id, String name, String phone, String email) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.email = email;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public List<String> getReservationIds() { return reservationIds; }
}
