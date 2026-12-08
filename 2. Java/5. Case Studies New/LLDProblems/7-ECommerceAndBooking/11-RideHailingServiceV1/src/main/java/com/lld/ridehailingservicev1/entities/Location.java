package com.lld.ridehailingservicev1.entities;

public class Location {
    private final double lat;
    private final double lng;

    public Location(double lat, double lng) { this.lat = lat; this.lng = lng; }

    public double distanceTo(Location other) {
        double dlat = this.lat - other.lat;
        double dlng = this.lng - other.lng;
        return Math.sqrt(dlat * dlat + dlng * dlng); // simplified euclidean in "km"
    }

    public double getLat() { return lat; }
    public double getLng() { return lng; }

    @Override
    public String toString() { return "(" + lat + ", " + lng + ")"; }
}
