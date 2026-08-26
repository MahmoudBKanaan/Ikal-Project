package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.customer.domain.CustomerAddress;
import com.ikal.ops.customer.domain.SaudiCity;
import com.ikal.ops.customer.domain.SaudiNeighborhood;
import com.ikal.ops.order.dto.DeliveryServiceabilityAssessment;
import com.ikal.ops.outlet.domain.OutletServiceArea;
import com.ikal.ops.outlet.domain.ServiceAreaStatus;
import com.ikal.ops.outlet.domain.ServiceAreaType;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class DeliveryServiceabilityEvaluatorTest {

    private static final UUID ABHA_ID =
            UUID.fromString("fce3fb95-1015-5b17-be7a-5c989d0ad603");
    private static final UUID KHAMIS_MUSHAYT_ID =
            UUID.fromString("80cac1c7-b541-5725-be2f-89502fa0a937");

    @Test
    void resolvedCatalogueAddressIsNotDeliverableWithoutAServiceArea() throws Exception {
        UUID cityId = UUID.randomUUID();
        CustomerAddress address = resolved(cityId, UUID.randomUUID());
        assertThat(DeliveryServiceabilityEvaluator.isDeliverable(address, List.of())).isFalse();
    }

    @Test
    void cityServiceAreaMatchesCanonicalCityIdOnly() throws Exception {
        UUID abhaId = UUID.randomUUID();
        UUID riyadhId = UUID.randomUUID();
        CustomerAddress abhaAddress = resolved(abhaId, UUID.randomUUID());
        OutletServiceArea abhaArea = cityArea(abhaId, null);
        OutletServiceArea riyadhArea = cityArea(riyadhId, null);

        assertThat(DeliveryServiceabilityEvaluator.isDeliverable(abhaAddress, List.of(abhaArea)))
                .isTrue();
        assertThat(DeliveryServiceabilityEvaluator.isDeliverable(abhaAddress, List.of(riyadhArea)))
                .isFalse();
    }

    @Test
    void abhaKhamisUrbanCoverageAcceptsBothCitiesAndRejectsEveryOtherCity() throws Exception {
        UUID anotherCityId = UUID.randomUUID();
        List<OutletServiceArea> approvedAreas = List.of(
                cityArea(ABHA_ID, null),
                cityArea(KHAMIS_MUSHAYT_ID, null));

        assertThat(DeliveryServiceabilityEvaluator.isDeliverable(
                resolved(ABHA_ID, UUID.randomUUID()), approvedAreas)).isTrue();
        assertThat(DeliveryServiceabilityEvaluator.isDeliverable(
                resolved(KHAMIS_MUSHAYT_ID, UUID.randomUUID()), approvedAreas)).isTrue();
        assertThat(DeliveryServiceabilityEvaluator.isDeliverable(
                resolved(anotherCityId, UUID.randomUUID()), approvedAreas)).isFalse();
    }

    @Test
    void unresolvedLegacyAddressIsNeverDeliverable() {
        CustomerAddress legacy = new CustomerAddress(
                UUID.randomUUID(), "Home", "Abha", "Al Nakheel", "Street 1",
                new BigDecimal("18.216400"), new BigDecimal("42.505300"), true);
        OutletServiceArea area = cityArea(UUID.randomUUID(), null);
        assertThat(DeliveryServiceabilityEvaluator.isDeliverable(legacy, List.of(area))).isFalse();
        assertThat(DeliveryServiceabilityAssessment.unmatched(
                        legacy, "ADDRESS_UNRESOLVED", false))
                .satisfies(assessment -> {
                    assertThat(assessment.deliverable()).isFalse();
                    assertThat(assessment.reasonCode()).isEqualTo("ADDRESS_UNRESOLVED");
                    assertThat(assessment.resolutionStatus()).isEqualTo("UNRESOLVED");
                    assertThat(assessment.canonicalPairActive()).isFalse();
                });
    }

    @Test
    void radiusAndPolygonTakePrecedenceOverBareCityMembership() throws Exception {
        UUID cityId = UUID.randomUUID();
        CustomerAddress inside = resolved(
                cityId, UUID.randomUUID(), new BigDecimal("18.216400"), new BigDecimal("42.505300"));
        CustomerAddress outside = resolved(
                cityId, UUID.randomUUID(), new BigDecimal("24.713600"), new BigDecimal("46.675300"));
        OutletServiceArea radius = radiusArea(cityId, 18.2164, 42.5053, new BigDecimal("5"));

        assertThat(DeliveryServiceabilityEvaluator.isDeliverable(inside, List.of(radius))).isTrue();
        assertThat(DeliveryServiceabilityEvaluator.isDeliverable(outside, List.of(radius))).isFalse();
        assertThat(DeliveryServiceabilityEvaluator.bestMatch(
                        inside, List.of(cityArea(cityId, null), radius)).orElseThrow())
                .isSameAs(radius);
    }

    private static CustomerAddress resolved(UUID cityId, UUID neighborhoodId) throws Exception {
        return resolved(cityId, neighborhoodId, new BigDecimal("18.216400"), new BigDecimal("42.505300"));
    }

    private static CustomerAddress resolved(
            UUID cityId, UUID neighborhoodId, BigDecimal latitude, BigDecimal longitude)
            throws Exception {
        SaudiCity city = new SaudiCity("15", "ابها", "Abha", "6");
        SaudiNeighborhood neighborhood = new SaudiNeighborhood(
                cityId, "10600015003", "وسط المدينة", "City Center");
        setId(city, cityId);
        setId(neighborhood, neighborhoodId);
        return new CustomerAddress(
                UUID.randomUUID(), "Home", city, neighborhood, "Street 1",
                latitude, longitude, true);
    }

    private static OutletServiceArea cityArea(UUID cityId, UUID neighborhoodId) {
        OutletServiceArea area = new OutletServiceArea(UUID.randomUUID(), "Abha", "أبها");
        area.updateCoverage(
                ServiceAreaType.CITY, "Abha", cityId, neighborhoodId, null, null, null, null,
                true, true, null);
        area.changeStatus(ServiceAreaStatus.ACTIVE);
        return area;
    }

    private static OutletServiceArea radiusArea(
            UUID cityId, double latitude, double longitude, BigDecimal radiusKm) {
        OutletServiceArea area = new OutletServiceArea(UUID.randomUUID(), "Abha radius", "أبها");
        area.updateCoverage(
                ServiceAreaType.RADIUS,
                "Abha",
                cityId,
                null,
                radiusKm,
                BigDecimal.valueOf(latitude),
                BigDecimal.valueOf(longitude),
                null,
                true,
                true,
                null);
        return area;
    }

    private static void setId(Object entity, UUID id) throws Exception {
        Field field = com.ikal.ops.common.domain.BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
