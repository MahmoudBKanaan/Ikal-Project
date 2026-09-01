package com.ikal.ops.delivery.domain;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Exact delivery-zone serviceability. Polygon matches before radius. Inactive
 * zones never cover a coordinate. A catalogue city/neighborhood pair is not used.
 */
public final class DeliveryZoneCoverage {
    private static final double EARTH_RADIUS_KM = 6371.0088d;
    private static final double SEGMENT_EPSILON = 1e-10d;
    private static final ObjectMapper JSON = new ObjectMapper();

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
        List<List<double[]>> rings = extractRings(geoJson);
        if (rings.isEmpty()) {
            return false;
        }
        if (onBoundary(longitude, latitude, rings)) return true;
        if (!insideRing(longitude, latitude, rings.getFirst())) return false;
        return rings.stream().skip(1).noneMatch(ring -> insideRing(longitude, latitude, ring));
    }

    public static boolean isValidPolygonGeoJson(String geoJson) {
        return geoJson != null && !geoJson.isBlank() && !extractRings(geoJson).isEmpty();
    }

    private static boolean insideRing(double longitude, double latitude, List<double[]> ring) {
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

    private static boolean onBoundary(double longitude, double latitude,
            List<List<double[]>> rings) {
        return rings.stream().anyMatch(ring -> {
            for (int i = 1; i < ring.size(); i++) {
                if (onSegment(longitude, latitude, ring.get(i - 1), ring.get(i))) return true;
            }
            return false;
        });
    }

    private static boolean onSegment(double longitude, double latitude,
            double[] start, double[] end) {
        double cross = (longitude - start[0]) * (end[1] - start[1])
                - (latitude - start[1]) * (end[0] - start[0]);
        if (Math.abs(cross) > SEGMENT_EPSILON) return false;
        return longitude >= Math.min(start[0], end[0]) - SEGMENT_EPSILON
                && longitude <= Math.max(start[0], end[0]) + SEGMENT_EPSILON
                && latitude >= Math.min(start[1], end[1]) - SEGMENT_EPSILON
                && latitude <= Math.max(start[1], end[1]) + SEGMENT_EPSILON;
    }

    private static List<List<double[]>> extractRings(String geoJson) {
        try {
            JsonNode geometry = JSON.readTree(geoJson);
            if (geometry == null || !geometry.isObject()) return List.of();
            if ("Feature".equals(geometry.path("type").asText())) {
                geometry = geometry.path("geometry");
            }
            if (!"Polygon".equals(geometry.path("type").asText())) return List.of();
            JsonNode coordinates = geometry.path("coordinates");
            if (!coordinates.isArray() || coordinates.isEmpty()) return List.of();
            ArrayList<List<double[]>> rings = new ArrayList<>();
            for (JsonNode ringNode : coordinates) {
                List<double[]> ring = extractRing(ringNode);
                if (ring.isEmpty()) return List.of();
                rings.add(ring);
            }
            return List.copyOf(rings);
        } catch (Exception ignored) {
            return List.of();
        }
    }

    private static List<double[]> extractRing(JsonNode ringNode) {
        if (!ringNode.isArray() || ringNode.size() < 4) return List.of();
        ArrayList<double[]> points = new ArrayList<>();
        for (JsonNode point : ringNode) {
            if (!point.isArray() || point.size() < 2
                    || !point.get(0).isNumber() || !point.get(1).isNumber()) {
                return List.of();
            }
            double longitude = point.get(0).doubleValue();
            double latitude = point.get(1).doubleValue();
            if (!Double.isFinite(longitude) || longitude < -180d || longitude > 180d
                    || !Double.isFinite(latitude) || latitude < -90d || latitude > 90d) {
                return List.of();
            }
            points.add(new double[] { longitude, latitude });
        }
        double[] first = points.getFirst();
        double[] last = points.getLast();
        if (first[0] != last[0] || first[1] != last[1]) return List.of();
        return List.copyOf(points);
    }
}
