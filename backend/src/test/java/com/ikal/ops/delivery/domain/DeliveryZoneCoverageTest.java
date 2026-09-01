package com.ikal.ops.delivery.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DeliveryZoneCoverageTest {
    @Test
    void activeRadiusZoneCoversInsidePointAndRejectsOutsideAndInactive() {
        DeliveryZone active = radius("ABHA-CENTRE", "18.216400", "42.505300", "5");
        DeliveryZone inactive = radius("ABHA-CLOSED", "18.216400", "42.505300", "5");
        inactive.configure(
                DeliveryGeometryType.RADIUS,
                new BigDecimal("18.216400"),
                new BigDecimal("42.505300"),
                new BigDecimal("5"),
                null,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                20,
                "SAR",
                DeliveryZoneStatus.INACTIVE);

        BigDecimal insideLat = new BigDecimal("18.220000");
        BigDecimal insideLon = new BigDecimal("42.510000");
        BigDecimal outsideLat = new BigDecimal("24.713600");
        BigDecimal outsideLon = new BigDecimal("46.675300");

        assertThat(DeliveryZoneCoverage.covers(active, insideLat, insideLon)).isTrue();
        assertThat(DeliveryZoneCoverage.covers(active, outsideLat, outsideLon)).isFalse();
        assertThat(DeliveryZoneCoverage.covers(inactive, insideLat, insideLon)).isFalse();
        assertThat(DeliveryZoneCoverage.selectCoveringZone(List.of(inactive, active), insideLat, insideLon))
                .isSameAs(active);
        assertThat(DeliveryZoneCoverage.selectCoveringZone(List.of(active), outsideLat, outsideLon))
                .isNull();
    }

    @Test
    void polygonMatchesBeforeRadiusWhenBothCoverThePoint() {
        DeliveryZone radius = radius("RADIUS", "18.216400", "42.505300", "50");
        DeliveryZone polygon = new DeliveryZone(
                UUID.randomUUID(), UUID.randomUUID(), "POLY", "Polygon zone", "منطقة مضلع");
        polygon.configure(
                DeliveryGeometryType.POLYGON,
                null,
                null,
                null,
                "{\"type\":\"Polygon\",\"coordinates\":[[[42.50,18.21],[42.52,18.21],[42.52,18.23],[42.50,18.23],[42.50,18.21]]]}",
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                15,
                "SAR",
                DeliveryZoneStatus.ACTIVE);

        DeliveryZone selected = DeliveryZoneCoverage.selectCoveringZone(
                List.of(radius, polygon),
                new BigDecimal("18.220000"),
                new BigDecimal("42.510000"));
        assertThat(selected).isSameAs(polygon);
    }

    @Test
    void polygonIncludesItsBoundaryAndExcludesInteriorHoles() {
        DeliveryZone polygon = new DeliveryZone(
                UUID.randomUUID(), UUID.randomUUID(), "POLY-HOLE", "Polygon", "مضلع");
        polygon.configure(
                DeliveryGeometryType.POLYGON,
                null,
                null,
                null,
                """
                {"type":"Polygon","coordinates":[
                  [[42.50,18.21],[42.54,18.21],[42.54,18.25],[42.50,18.25],[42.50,18.21]],
                  [[42.51,18.22],[42.53,18.22],[42.53,18.24],[42.51,18.24],[42.51,18.22]]
                ]}
                """,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                15,
                "SAR",
                DeliveryZoneStatus.ACTIVE);

        assertThat(DeliveryZoneCoverage.covers(
                polygon, new BigDecimal("18.210000"), new BigDecimal("42.520000"))).isTrue();
        assertThat(DeliveryZoneCoverage.covers(
                polygon, new BigDecimal("18.215000"), new BigDecimal("42.505000"))).isTrue();
        assertThat(DeliveryZoneCoverage.covers(
                polygon, new BigDecimal("18.230000"), new BigDecimal("42.520000"))).isFalse();
    }

    @Test
    void malformedOrNonPolygonGeoJsonIsRejectedWhenZoneIsConfigured() {
        DeliveryZone zone = new DeliveryZone(
                UUID.randomUUID(), UUID.randomUUID(), "INVALID", "Invalid", "غير صالح");

        assertThatThrownBy(() -> zone.configure(
                DeliveryGeometryType.POLYGON, null, null, null,
                "{\"coordinates\":[[[42.50,18.21],[42.52,18.21],[42.50,18.21]]]}",
                BigDecimal.ZERO, BigDecimal.ZERO, 15, "SAR", DeliveryZoneStatus.ACTIVE))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("valid GeoJSON Polygon");
    }

    private static DeliveryZone radius(String code, String lat, String lon, String km) {
        DeliveryZone zone = new DeliveryZone(
                UUID.randomUUID(), UUID.randomUUID(), code, code + " en", code + " ar");
        zone.configure(
                DeliveryGeometryType.RADIUS,
                new BigDecimal(lat),
                new BigDecimal(lon),
                new BigDecimal(km),
                null,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                25,
                "SAR",
                DeliveryZoneStatus.ACTIVE);
        return zone;
    }
}
