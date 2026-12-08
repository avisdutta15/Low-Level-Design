package com.lld.googlecalendar.entities;

import com.lld.googlecalendar.enums.RSVPStatus;

public class Invitee {
    private final User user;
    private RSVPStatus status;

    public Invitee(User user) {
        this.user = user;
        this.status = RSVPStatus.PENDING;
    }

    public User getUser() { return user; }
    public RSVPStatus getStatus() { return status; }
    public void setStatus(RSVPStatus status) { this.status = status; }
}
