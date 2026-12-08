package com.lld.restaurantmanagementsystemv2.entities;

import com.lld.restaurantmanagementsystemv2.enums.SeatingArrangement;
import com.lld.restaurantmanagementsystemv2.enums.TableStatus;
import com.lld.restaurantmanagementsystemv2.staff.Waiter;

public class Table {
    private final String id;
    private final int capacity;
    private final SeatingArrangement arrangement;
    private volatile TableStatus status;
    private Waiter assignedWaiter;

    public Table(String id, int capacity, SeatingArrangement arrangement) {
        this.id = id;
        this.capacity = capacity;
        this.arrangement = arrangement;
        this.status = TableStatus.AVAILABLE;
    }

    public void assignWaiter(Waiter waiter) { this.assignedWaiter = waiter; }
    public String getId() { return id; }
    public int getCapacity() { return capacity; }
    public SeatingArrangement getArrangement() { return arrangement; }
    public TableStatus getStatus() { return status; }
    public void setStatus(TableStatus status) { this.status = status; }
    public Waiter getAssignedWaiter() { return assignedWaiter; }
}
