package com.lld.onlinefooddeliveryservice.matching;

import com.lld.onlinefooddeliveryservice.entities.DeliveryPartner;
import com.lld.onlinefooddeliveryservice.entities.Location;
import com.lld.onlinefooddeliveryservice.enums.PartnerStatus;

import java.util.List;

public class NearestFirstStrategy implements MatchingStrategy {
    @Override
    public DeliveryPartner findPartner(List<DeliveryPartner> available, Location restaurantLocation) {
        DeliveryPartner nearest = null;
        double minDist = Double.MAX_VALUE;
        for (DeliveryPartner p : available) {
            if (p.getStatus() != PartnerStatus.AVAILABLE) continue;
            double dist = p.getLocation().distanceTo(restaurantLocation);
            if (dist < minDist) { minDist = dist; nearest = p; }
        }
        return nearest;
    }
}
