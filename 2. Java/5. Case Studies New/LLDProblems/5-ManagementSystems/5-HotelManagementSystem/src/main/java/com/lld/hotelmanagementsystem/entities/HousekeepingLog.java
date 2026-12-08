package com.lld.hotelmanagementsystem.entities;

import com.lld.hotelmanagementsystem.enums.HousekeepingTask;

import java.time.LocalDateTime;

public class HousekeepingLog {
    private final String roomId;
    private final String staffName;
    private final HousekeepingTask task;
    private final LocalDateTime timestamp;

    public HousekeepingLog(String roomId, HousekeepingTask task, String staffName) {
        this.roomId = roomId;
        this.task = task;
        this.staffName = staffName;
        this.timestamp = LocalDateTime.now();
    }

    public String getRoomId() { return roomId; }
    public String getStaffName() { return staffName; }
    public HousekeepingTask getTask() { return task; }
    public LocalDateTime getTimestamp() { return timestamp; }

    @Override
    public String toString() {
        return "HousekeepingLog { room=" + roomId + ", task=" + task + ", staff=" + staffName + ", at=" + timestamp + " }";
    }
}
