package com.lld.onlinefooddeliveryservice.matching;

import com.lld.onlinefooddeliveryservice.entities.DeliveryPartner;
import com.lld.onlinefooddeliveryservice.entities.Location;

import java.util.List;

public interface MatchingStrategy {
    DeliveryPartner findPartner(List<DeliveryPartner> available, Location restaurantLocation);
}
