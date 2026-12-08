package com.lld.hotelmanagementsystem.entities;

public class Bill {
    private final double roomCost;
    private final double servicesCost;
    private final double total;

    public Bill(double roomCost, double servicesCost) {
        this.roomCost = roomCost;
        this.servicesCost = servicesCost;
        this.total = roomCost + servicesCost;
    }

    public double getRoomCost() { return roomCost; }
    public double getServicesCost() { return servicesCost; }
    public double getTotal() { return total; }

    @Override
    public String toString() {
        return "Bill { roomCost=₹" + roomCost + ", servicesCost=₹" + servicesCost + ", total=₹" + total + " }";
    }
}
