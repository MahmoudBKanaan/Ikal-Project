package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.kitchen.domain.Kitchen;
import com.ikal.ops.kitchen.domain.KitchenType;
import com.ikal.ops.kitchen.repository.KitchenRepository;
import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultOrderKitchenCandidateResolverTest {
    @Mock private KitchenRepository kitchens;

    @Test
    void resolvesCandidatesFromActiveBrandKitchenRoutingInRepositoryOrder() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        Kitchen first = kitchen(companyId, outletId, "Central Kitchen");
        Kitchen second = kitchen(companyId, outletId, "North Kitchen");
        when(kitchens.findActiveBrandRoutingCandidates(companyId, brandId, outletId))
                .thenReturn(List.of(first, second));

        List<UUID> candidates = resolver().resolveCandidates(companyId, brandId, outletId);

        assertThat(candidates).containsExactly(first.getId(), second.getId());
        verify(kitchens).findActiveBrandRoutingCandidates(companyId, brandId, outletId);
        assertThatThrownBy(() -> candidates.add(UUID.randomUUID()))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void supportsBrandWideCandidateDiscoveryWhenOutletIsNotSelected() {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        when(kitchens.findActiveBrandRoutingCandidates(companyId, brandId, null))
                .thenReturn(List.of());

        assertThat(resolver().resolveCandidates(companyId, brandId, null)).isEmpty();
        verify(kitchens).findActiveBrandRoutingCandidates(companyId, brandId, null);
    }

    @Test
    void preservesTheSameSharedKitchenCandidateAcrossLinkedBrandResolutions() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID firstBrandId = UUID.randomUUID();
        UUID secondBrandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        Kitchen shared = kitchen(companyId, outletId, "Shared Kitchen",
                KitchenType.SHARED_KITCHEN);
        when(kitchens.findActiveBrandRoutingCandidates(companyId, firstBrandId, outletId))
                .thenReturn(List.of(shared));
        when(kitchens.findActiveBrandRoutingCandidates(companyId, secondBrandId, outletId))
                .thenReturn(List.of(shared));

        assertThat(resolver().resolveCandidates(companyId, firstBrandId, outletId))
                .containsExactly(shared.getId());
        assertThat(resolver().resolveCandidates(companyId, secondBrandId, outletId))
                .containsExactly(shared.getId());
    }

    @Test
    void requiresTenantAndBrandBeforeRepositoryAccess() {
        assertThatThrownBy(() -> resolver().resolveCandidates(
                null, UUID.randomUUID(), null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("ikalCompanyId is required");
        assertThatThrownBy(() -> resolver().resolveCandidates(
                UUID.randomUUID(), null, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("brandId is required");
        verifyNoInteractions(kitchens);
    }

    private DefaultOrderKitchenCandidateResolver resolver() {
        return new DefaultOrderKitchenCandidateResolver(kitchens);
    }

    private static Kitchen kitchen(UUID companyId, UUID outletId, String name) throws Exception {
        return kitchen(companyId, outletId, name, KitchenType.BRAND_KITCHEN);
    }

    private static Kitchen kitchen(UUID companyId, UUID outletId, String name, KitchenType type)
            throws Exception {
        Kitchen kitchen = new Kitchen(companyId, outletId, name,
                "\u0645\u0637\u0628\u062e",
                type);
        Field id = BaseEntity.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(kitchen, UUID.randomUUID());
        return kitchen;
    }
}
