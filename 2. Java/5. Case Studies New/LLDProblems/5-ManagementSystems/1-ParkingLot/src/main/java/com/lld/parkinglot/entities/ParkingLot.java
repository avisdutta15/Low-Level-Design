package com.lld.parkinglot.entities;

import com.lld.parkinglot.enums.PaymentStatus;
import com.lld.parkinglot.enums.VehicleType;
import com.lld.parkinglot.entities.payment.PaymentResult;
import com.lld.parkinglot.observer.EventType;
import com.lld.parkinglot.observer.ParkingEvent;
import com.lld.parkinglot.observer.ParkingObserver;
import com.lld.parkinglot.strategies.payment.PaymentModeStrategy;
import com.lld.parkinglot.strategies.payment.PaymentProcessor;
import com.lld.parkinglot.strategies.pricing.ParkingFeeStrategy;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;

public class ParkingLot {
    private static volatile ParkingLot instance;
    private static final Object lock = new Object();

    private final List<ParkingFloor> floors = new CopyOnWriteArrayList<>();
    private final Map<String, Ticket> parkingTickets = new ConcurrentHashMap<>();
    private final ParkingFeeStrategy parkingFeeStrategy;
    private final PaymentProcessor paymentProcessor;
    private final List<ParkingObserver> observers = new CopyOnWriteArrayList<>();

    private ParkingLot(ParkingFeeStrategy parkingFeeStrategy, PaymentProcessor paymentProcessor) {
        this.parkingFeeStrategy = parkingFeeStrategy;
        this.paymentProcessor = paymentProcessor;
    }

    public static ParkingLot getInstance(ParkingFeeStrategy parkingFeeStrategy, PaymentProcessor paymentProcessor) {
        if (instance == null) {
            synchronized (lock) {
                if (instance == null) {
                    instance = new ParkingLot(parkingFeeStrategy, paymentProcessor);
                }
            }
        }
        return instance;
    }

    public void addFloor(ParkingFloor floor) {
        floors.add(floor);
    }

    public void addParkingSpot(int floorId, ParkingSpot spot) {
        ParkingFloor floor = floors.stream()
                .filter(f -> f.getFloorId() == floorId)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Floor not found : " + floorId));

        floor.addParkingSpot(spot);
        notifyObservers(new ParkingEvent(spot.getVehicleType(), EventType.SPOT_ADDED));
    }

    public Ticket park(Vehicle vehicle) {
        ParkingSpot spot;
        for (ParkingFloor floor : floors) {
            spot = floor.findAndPark(vehicle);
            if (spot != null) {
                Ticket ticket = new Ticket(floor, spot);
                parkingTickets.put(ticket.getId(), ticket);
                notifyObservers(new ParkingEvent(vehicle.getVehicleType(), EventType.PARKED));
                return ticket;
            }
        }
        throw new RuntimeException("Parking is Full");
    }

    public void unPark(String ticketId, PaymentModeStrategy paymentModeStrategy) {
        Ticket ticket = parkingTickets.remove(ticketId);
        if (ticket == null)
            throw new RuntimeException("Invalid Ticket Exception");
        ticket.setExitTime(LocalDateTime.now());

        double fee = parkingFeeStrategy.calculateFee(ticket);
        PaymentResult result = paymentProcessor.processPayment(paymentModeStrategy, ticketId, fee);
        if (result.getStatus().equals(PaymentStatus.SUCCESS)) {
            VehicleType type = ticket.getSpot().getVehicleType();
            ticket.getFloor().unpark(ticket.getSpot());
            notifyObservers(new ParkingEvent(type, EventType.UNPARKED));
        } else {
            ticket.setExitTime(null);
            parkingTickets.put(ticketId, ticket);
        }
    }

    // ===== Observer Pattern =====
    public void subscribe(ParkingObserver observer) { observers.add(observer); }
    public void unsubscribe(ParkingObserver observer) { observers.remove(observer); }

    private void notifyObservers(ParkingEvent event) {
        for (ParkingObserver observer : observers) {
            observer.onEvent(event);
        }
    }
}
