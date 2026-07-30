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
    void candidateQueryUsesActiveBrandKitchenRoutingAndTenantSafeKitchenFilters()
            throws Exception {
        Method method = KitchenRepository.class.getMethod(
                "findActiveBrandRoutingCandidates", UUID.class, UUID.class, UUID.class);
        String query = method.getAnnotation(Query.class).value();

        assertThat(method.getReturnType()).isEqualTo(List.class);
        assertThat(query)
                .contains("from BrandKitchen brandKitchen")
                .contains("join Brand brand on brand.id = brandKitchen.brandId")
                .contains("join Kitchen kitchen on kitchen.id = brandKitchen.kitchenId")
                .contains("brandKitchen.brandId = :brandId")
                .contains("BrandKitchenStatus.ACTIVE")
                .contains("brandKitchen.deletedAt is null")
                .contains("brand.ikalCompanyId = :ikalCompanyId")
                .contains("brand.deletedAt is null")
                .contains("kitchen.ikalCompanyId = :ikalCompanyId")
                .contains("KitchenStatus.ACTIVE")
                .contains("kitchen.deletedAt is null")
                .contains(":outletId is null or kitchen.outletId = :outletId")
                .contains("order by kitchen.nameEn asc, kitchen.id asc");
        assertThat(method.getGenericReturnType().getTypeName())
                .contains(Kitchen.class.getName());
    }
}
