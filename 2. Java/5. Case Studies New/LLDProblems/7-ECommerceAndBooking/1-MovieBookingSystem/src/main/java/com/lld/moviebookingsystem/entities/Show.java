package com.lld.moviebookingsystem.entities;

import com.lld.moviebookingsystem.enums.SeatType;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class Show {
    private final String id;
    private final Movie movie;
    private final Screen screen;
    private final LocalDateTime dateTime;
    private final Map<String, ShowSeat> seatMap = new ConcurrentHashMap<>();

    public Show(String id, Movie movie, Screen screen, LocalDateTime dateTime, Map<SeatType, Double> pricing) {
        this.id = id;
        this.movie = movie;
        this.screen = screen;
        this.dateTime = dateTime;
        generateSeats(pricing);
    }

    private void generateSeats(Map<SeatType, Double> pricing) {
        for (int row = 0; row < screen.getRows(); row++) {
            char rowChar = (char) ('A' + row);
            // First 2 rows VIP, next 2 PREMIUM, rest REGULAR
            SeatType type;
            if (row < 2) type = SeatType.VIP;
            else if (row < 4) type = SeatType.PREMIUM;
            else type = SeatType.REGULAR;

            double price = pricing.getOrDefault(type, 200.0);

            for (int col = 1; col <= screen.getSeatsPerRow(); col++) {
                String seatId = rowChar + "" + col;
                seatMap.put(seatId, new ShowSeat(seatId, type, price));
            }
        }
    }

    public List<ShowSeat> getAvailableSeats() {
        List<ShowSeat> available = new ArrayList<>();
        for (ShowSeat seat : seatMap.values()) {
            if (seat.isAvailable()) available.add(seat);
        }
        available.sort((a, b) -> a.getSeatId().compareTo(b.getSeatId()));
        return available;
    }

    public ShowSeat getSeat(String seatId) { return seatMap.get(seatId); }
    public String getId() { return id; }
    public Movie getMovie() { return movie; }
    public Screen getScreen() { return screen; }
    public LocalDateTime getDateTime() { return dateTime; }
    public Map<String, ShowSeat> getSeatMap() { return seatMap; }
}
