package com.ikal.ops.delivery.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Exact delivery-zone serviceability. Polygon matches before radius. Inactive
 * zones never cover a coordinate. A catalogue city/neighborhood pair is not used.
 */
public final class DeliveryZoneCoverage {
    private static final double EARTH_RADIUS_KM = 6371.0088d;
    private static final Pattern COORDINATE_PAIR = Pattern.compile(
            "\\[\\s*(-?\\d+(?:\\.\\d+)?)\\s*,\\s*(-?\\d+(?:\\.\\d+)?)\\s*\\]");

    private DeliveryZoneCoverage() {
    }

    public static DeliveryZone selectCoveringZone(
            List<DeliveryZone> zones, BigDecimal latitude, BigDecimal longitude) {
        if (zones == null || latitude == null || longitude == null) {
            return null;
        }
        List<DeliveryZone> covering = zones.stream()
                .filter(zone -> covers(zone, latitude, longitude))
                .sorted(Comparator.comparing((DeliveryZone zone) ->
                                zone.getGeometryType() == DeliveryGeometryType.POLYGON ? 0 : 1)
                        .thenComparing(DeliveryZone::getNameEn))
                .toList();
        return covering.isEmpty() ? null : covering.getFirst();
    }

    public static boolean covers(DeliveryZone zone, BigDecimal latitude, BigDecimal longitude) {
        if (zone == null
                || zone.isDeleted()
                || zone.getStatus() != DeliveryZoneStatus.ACTIVE
                || latitude == null
                || longitude == null
                || zone.getGeometryType() == null) {
            return false;
        }
        if (zone.getGeometryType() == DeliveryGeometryType.POLYGON) {
            return pointInPolygon(longitude.doubleValue(), latitude.doubleValue(), zone.getGeoJson());
        }
        return withinRadius(zone, latitude.doubleValue(), longitude.doubleValue());
    }

    private static boolean withinRadius(DeliveryZone zone, double latitude, double longitude) {
        if (zone.getRadiusKm() == null
                || zone.getCenterLatitude() == null
                || zone.getCenterLongitude() == null) {
            return false;
        }
        return haversineKm(
                latitude,
                longitude,
                zone.getCenterLatitude().doubleValue(),
                zone.getCenterLongitude().doubleValue())
                <= zone.getRadiusKm().doubleValue();
    }

    static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.min(1d, Math.sqrt(a)));
    }

    static boolean pointInPolygon(double longitude, double latitude, String geoJson) {
        if (geoJson == null || geoJson.isBlank()) {
            return false;
        }
        List<double[]> ring = extractFirstRing(geoJson);
        if (ring.size() < 4) {
            return false;
        }
        boolean inside = false;
        for (int i = 0, j = ring.size() - 1; i < ring.size(); j = i++) {
            double xi = ring.get(i)[0];
            double yi = ring.get(i)[1];
            double xj = ring.get(j)[0];
            double yj = ring.get(j)[1];
            boolean intersect = ((yi > latitude) != (yj > latitude))
                    && (longitude < (xj - xi) * (latitude - yi) / (yj - yi) + xi);
            if (intersect) {
                inside = !inside;
            }
        }
        return inside;
    }

    private static List<double[]> extractFirstRing(String geoJson) {
        ArrayList<double[]> points = new ArrayList<>();
        Matcher matcher = COORDINATE_PAIR.matcher(geoJson);
        while (matcher.find()) {
            points.add(new double[] {
                    Double.parseDouble(matcher.group(1)),
                    Double.parseDouble(matcher.group(2))
            });
        }
        return points;
    }
}
