package com.ikal.ops.delivery.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.delivery.domain.CarrierVehicleType;
import com.ikal.ops.delivery.domain.CarrierZoneEligibility;
import com.ikal.ops.delivery.domain.Courier;
import com.ikal.ops.delivery.repository.CarrierZoneEligibilityRepository;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class CarrierZoneEligibilitySynchronizerTest {
    private static final Instant NOW = Instant.parse("2026-08-27T12:00:00Z");

    @Test
    void retainsExistingLinksAndOnlyDeletesAndInsertsTheDifference() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID carrierId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UUID removedZoneId = UUID.randomUUID();
        UUID retainedZoneId = UUID.randomUUID();
        UUID addedZoneId = UUID.randomUUID();
        Courier carrier = carrier(companyId, carrierId);
        CarrierZoneEligibility removed = new CarrierZoneEligibility(
                companyId, carrierId, removedZoneId, actorId, NOW);
        CarrierZoneEligibility retained = new CarrierZoneEligibility(
                companyId, carrierId, retainedZoneId, actorId, NOW);
        CarrierZoneEligibilityRepository repository = mock(CarrierZoneEligibilityRepository.class);
        when(repository.findAllByCarrierId(carrierId)).thenReturn(List.of(removed, retained));
        CarrierZoneEligibilitySynchronizer synchronizer =
                new CarrierZoneEligibilitySynchronizer(repository);

        synchronizer.synchronize(
                companyId, carrier, Set.of(retainedZoneId, addedZoneId), actorId, NOW);

        verify(repository).deleteAllInBatch(List.of(removed));
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<CarrierZoneEligibility>> additions = ArgumentCaptor.forClass(List.class);
        verify(repository).saveAll(additions.capture());
        assertThat(additions.getValue()).singleElement().satisfies(value -> {
            assertThat(value.getCarrierId()).isEqualTo(carrierId);
            assertThat(value.getZoneId()).isEqualTo(addedZoneId);
        });
    }

    @Test
    void identicalSelectionDoesNotRewriteUniqueLinks() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID carrierId = UUID.randomUUID();
        UUID zoneId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        Courier carrier = carrier(companyId, carrierId);
        CarrierZoneEligibility existing = new CarrierZoneEligibility(
                companyId, carrierId, zoneId, actorId, NOW);
        CarrierZoneEligibilityRepository repository = mock(CarrierZoneEligibilityRepository.class);
        when(repository.findAllByCarrierId(carrierId)).thenReturn(List.of(existing));
        CarrierZoneEligibilitySynchronizer synchronizer =
                new CarrierZoneEligibilitySynchronizer(repository);

        synchronizer.synchronize(companyId, carrier, Set.of(zoneId), actorId, NOW);

        verify(repository, never()).deleteAllInBatch(anyList());
        verify(repository, never()).saveAll(anyList());
    }

    private static Courier carrier(UUID companyId, UUID carrierId) throws Exception {
        Courier carrier = new Courier(companyId, UUID.randomUUID(), null, null,
                "TEST", "Test carrier", "+966500000099",
                CarrierVehicleType.MOTORCYCLE, null, null, true, 100, 2);
        Field id = BaseEntity.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(carrier, carrierId);
        return carrier;
    }
}
