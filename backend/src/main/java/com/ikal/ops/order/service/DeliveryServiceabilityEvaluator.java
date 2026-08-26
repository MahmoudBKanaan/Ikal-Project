package com.ikal.ops.order.service;

import com.ikal.ops.customer.domain.CustomerAddress;
import com.ikal.ops.outlet.domain.OutletServiceArea;
import com.ikal.ops.outlet.domain.ServiceAreaStatus;
import com.ikal.ops.outlet.domain.ServiceAreaType;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Precedence: unresolved address is never deliverable; polygon, then radius, then city/neighborhood IDs. */
public final class DeliveryServiceabilityEvaluator {
    private static final double EARTH_RADIUS_KM = 6371.0088d;

    private DeliveryServiceabilityEvaluator() {
    }

    public static boolean isDeliverable(CustomerAddress address, List<OutletServiceArea> areas) {
        if (address == null || !address.isResolvedForDelivery()) {
            return false;
        }
        if (address.getLatitude() == null || address.getLongitude() == null) {
            return false;
        }
        if (areas == null || areas.isEmpty()) {
            return false;
        }
        return bestMatch(address, areas).isPresent();
    }

    static Optional<OutletServiceArea> bestMatch(
            CustomerAddress address, List<OutletServiceArea> areas) {
        if (address == null || areas == null) {
            return Optional.empty();
        }
        return areas.stream()
                .filter(area -> matches(address, area))
                .min(Comparator.comparingInt(DeliveryServiceabilityEvaluator::matchPriority));
    }

    private static int matchPriority(OutletServiceArea area) {
        return switch (area.getAreaType()) {
            case POLYGON -> 0;
            case RADIUS -> 1;
            case CITY -> 2;
        };
    }

    static boolean matches(CustomerAddress address, OutletServiceArea area) {
        if (area == null
                || area.isDeleted()
                || area.getStatus() != ServiceAreaStatus.ACTIVE
                || !area.isDeliveryEnabled()) {
            return false;
        }
        if (!idsCompatible(address, area)) {
            return false;
        }
        ServiceAreaType type = area.getAreaType();
        if (type == ServiceAreaType.POLYGON) {
            return pointInPolygon(address, area.getGeoJson());
        }
        if (type == ServiceAreaType.RADIUS) {
            return withinRadius(address, area);
        }
        return area.getCityId() != null && area.getCityId().equals(address.getCityId());
    }

    private static boolean idsCompatible(CustomerAddress address, OutletServiceArea area) {
        if (area.getCityId() != null && !area.getCityId().equals(address.getCityId())) {
            return false;
        }
        if (area.getNeighborhoodId() != null
                && !area.getNeighborhoodId().equals(address.getNeighborhoodId())) {
            return false;
        }
        return true;
    }

    private static boolean withinRadius(CustomerAddress address, OutletServiceArea area) {
        if (area.getRadiusKm() == null
                || area.getCenterLatitude() == null
                || area.getCenterLongitude() == null) {
            return false;
        }
        double distance = haversineKm(
                address.getLatitude().doubleValue(),
                address.getLongitude().doubleValue(),
                area.getCenterLatitude().doubleValue(),
                area.getCenterLongitude().doubleValue());
        return distance <= area.getRadiusKm().doubleValue();
    }

    static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.min(1d, Math.sqrt(a)));
    }

    static boolean pointInPolygon(CustomerAddress address, String geoJson) {
        if (geoJson == null || geoJson.isBlank()) {
            return false;
        }
        List<double[]> ring = extractFirstRing(geoJson);
        if (ring.size() < 4) {
            return false;
        }
        return contains(ring, address.getLongitude().doubleValue(), address.getLatitude().doubleValue());
    }

    private static List<double[]> extractFirstRing(String geoJson) {
        // Minimal GeoJSON parser for Polygon/MultiPolygon coordinate pairs. Catalogue matching
        // never uses this string as a city/neighborhood identity.
        java.util.ArrayList<double[]> points = new java.util.ArrayList<>();
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("\\[\\s*(-?\\d+(?:\\.\\d+)?)\\s*,\\s*(-?\\d+(?:\\.\\d+)?)\\s*\\]")
                .matcher(geoJson);
        while (matcher.find()) {
            points.add(new double[] {
                    Double.parseDouble(matcher.group(1)),
                    Double.parseDouble(matcher.group(2))
            });
        }
        return points;
    }

    private static boolean contains(List<double[]> ring, double x, double y) {
        boolean inside = false;
        for (int i = 0, j = ring.size() - 1; i < ring.size(); j = i++) {
            double xi = ring.get(i)[0];
            double yi = ring.get(i)[1];
            double xj = ring.get(j)[0];
            double yj = ring.get(j)[1];
            boolean intersect = ((yi > y) != (yj > y))
                    && (x < (xj - xi) * (y - yi) / (yj - yi + 0.0) + xi);
            if (intersect) {
                inside = !inside;
            }
        }
        return inside;
    }

    public static boolean hasCoordinates(BigDecimal latitude, BigDecimal longitude) {
        return latitude != null && longitude != null;
    }
}
