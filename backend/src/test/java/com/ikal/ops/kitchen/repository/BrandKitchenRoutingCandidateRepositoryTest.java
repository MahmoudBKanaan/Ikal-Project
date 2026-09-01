package com.ikal.ops.kitchen.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.kitchen.domain.Kitchen;
import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Query;

@Tag("unit")
class BrandKitchenRoutingCandidateRepositoryTest {
    @Test
    void candidateQueryUsesOutletBrandOwnershipAndTenantSafeKitchenFilters()
            throws Exception {
        Method method = KitchenRepository.class.getMethod(
                "findActiveBrandRoutingCandidates", UUID.class, UUID.class, UUID.class);
        String query = method.getAnnotation(Query.class).value();

        assertThat(method.getReturnType()).isEqualTo(List.class);
        assertThat(query)
                .contains("from Kitchen kitchen join Outlet outlet on outlet.id = kitchen.outletId")
                .contains("outlet.ikalCompanyId = :ikalCompanyId")
                .contains("outlet.brandId = :brandId")
                .contains("kitchen.ikalCompanyId = :ikalCompanyId")
                .contains("KitchenStatus.ACTIVE")
                .contains("kitchen.deletedAt is null")
                .contains(":outletId is null or outlet.id = :outletId")
                .contains("order by kitchen.nameEn, kitchen.id");
        assertThat(method.getGenericReturnType().getTypeName())
                .contains(Kitchen.class.getName());
    }
}
