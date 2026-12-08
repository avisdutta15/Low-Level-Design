package com.lld.ridehailingservicev1.entities;

import com.lld.ridehailingservicev1.enums.RideType;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class FareEstimate {
    private final String id;
    private final List<RideOption> options;
    private final Location pickup;
    private final Location drop;
    private final LocalDateTime createdAt;
    private final Duration ttl;

    public FareEstimate(List<RideOption> options, Location pickup, Location drop, Duration ttl) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.options = options;
        this.pickup = pickup;
        this.drop = drop;
        this.createdAt = LocalDateTime.now();
        this.ttl = ttl;
    }

    public boolean isExpired() { return LocalDateTime.now().isAfter(createdAt.plus(ttl)); }

    public RideOption getOption(RideType type) {
        for (RideOption opt : options) {
            if (opt.getType() == type) return opt;
        }
        return null;
    }

    public String getId() { return id; }
    public List<RideOption> getOptions() { return options; }
    public Location getPickup() { return pickup; }
    public Location getDrop() { return drop; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
