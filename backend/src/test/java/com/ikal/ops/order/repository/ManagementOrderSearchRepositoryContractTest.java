package com.ikal.ops.order.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Tag("unit")
class ManagementOrderSearchRepositoryContractTest {
    @Test
    void queryIsTenantScopedSoftDeleteAwareFilteredAndDeterministicallyPaged() {
        Method method = Arrays.stream(OrderRepository.class.getMethods())
                .filter(candidate -> candidate.getName().equals("searchManagementOrders"))
                .findFirst().orElseThrow();
        String query = method.getAnnotation(Query.class).value();

        assertThat(query).contains("o.ikalCompanyId = :companyId");
        assertThat(query).contains("o.deletedAt is null");
        assertThat(query).contains(":legalEntityId is null");
        assertThat(query).contains(":brandId is null");
        assertThat(query).contains(":outletId is null");
        assertThat(query).contains(":kitchenId is null");
        assertThat(query).contains(":customerId is null");
        assertThat(query).contains(":salesChannelId is null");
        assertThat(query).contains("coalesce(:status, o.status)");
        assertThat(query).contains(":operationalOnly = false");
        assertThat(query).contains("OrderStatus.PLACED", "OrderStatus.OUT_FOR_DELIVERY");
        assertThat(query).contains("coalesce(:orderType, o.orderType)");
        assertThat(query).contains("coalesce(:placedFrom, o.placedAt)", "coalesce(:placedTo, o.placedAt)");
        assertThat(query).contains(":broadAccess = true");
        assertThat(query).contains("o.legalEntityId in :allowedLegalEntityIds");
        assertThat(query).contains("o.brandId in :allowedBrandIds");
        assertThat(query).contains("o.outletId in :allowedOutletIds");
        assertThat(query).contains("scopedItem.kitchenId in :allowedKitchenIds");
        assertThat(query).contains("order by o.createdAt desc, o.id desc");
    }

    @Test
    void queryExposesEveryFilterAsAnExplicitNamedParameterAndReturnsAPage() {
        Method method = Arrays.stream(OrderRepository.class.getMethods())
                .filter(candidate -> candidate.getName().equals("searchManagementOrders"))
                .findFirst().orElseThrow();

        Set<String> parameterNames = Arrays.stream(method.getParameters())
                .map(parameter -> parameter.getAnnotation(Param.class))
                .map(annotation -> annotation == null ? null : annotation.value())
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());

        assertThat(method.getReturnType()).isEqualTo(Page.class);
        assertThat(parameterNames).containsExactlyInAnyOrder(
                "companyId", "legalEntityId", "brandId", "outletId", "kitchenId",
                "customerId", "salesChannelId", "status", "operationalOnly", "orderType", "placedFrom",
                "placedTo", "broadAccess", "allowedLegalEntityIds", "allowedBrandIds",
                "allowedOutletIds", "allowedKitchenIds");
        assertThat(method.getParameterCount()).isEqualTo(parameterNames.size() + 1);
        assertThat(method.getParameters()[method.getParameterCount() - 1].getType()
                .getName()).isEqualTo("org.springframework.data.domain.Pageable");
    }
}
