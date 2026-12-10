package com.lld.restaurantmanagementsystemv1.entities;

import com.lld.restaurantmanagementsystemv1.enums.SeatingArrangement;
import com.lld.restaurantmanagementsystemv1.enums.TableStatus;

// A restaurant table with capacity, seating arrangement, and status.
// Status lifecycle: AVAILABLE -> RESERVED (booked) or OCCUPIED (seated) -> AVAILABLE (freed).
public class Table {
    private final String id;
    private final int capacity;
    private final SeatingArrangement arrangement;
    private TableStatus status;
    private Waiter assignedWaiter;

    public Table(String id, int capacity, SeatingArrangement arrangement) {
        this.id = id;
        this.capacity = capacity;
        this.arrangement = arrangement;
        this.status = TableStatus.AVAILABLE;
    }

    public String getId() { return id; }
    public int getCapacity() { return capacity; }
    public SeatingArrangement getArrangement() { return arrangement; }
    public TableStatus getStatus() { return status; }
    public void setStatus(TableStatus status) { this.status = status; }
    public Waiter getAssignedWaiter() { return assignedWaiter; }
    public void setAssignedWaiter(Waiter waiter) { this.assignedWaiter = waiter; }

    @Override
    public String toString() {
        return String.format("Table %s (%d-seat %s) [%s]", id, capacity, arrangement, status);
    }
}
