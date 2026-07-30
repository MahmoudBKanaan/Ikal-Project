package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class JdbcCustomerOrderComplaintEligibilityTest {
    @Mock private JdbcTemplate jdbcTemplate;

    @Test
    void failsClosedUntilOrdersTableExists() {
        when(jdbcTemplate.queryForObject(
                "SELECT to_regclass('public.orders') IS NOT NULL", Boolean.class))
                .thenReturn(false);

        assertThat(new JdbcCustomerOrderComplaintEligibility(jdbcTemplate)
                .isOrderOwnedByCustomerAndBrand(
                        UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()))
                .isFalse();
    }

    @Test
    void checksOrderCustomerBrandAndSoftDeleteTogether() {
        UUID orderId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        when(jdbcTemplate.queryForObject(
                "SELECT to_regclass('public.orders') IS NOT NULL", Boolean.class))
                .thenReturn(true);
        when(jdbcTemplate.queryForObject(
                contains("ikal_company_id = ?"),
                eq(Boolean.class), eq(orderId), eq(companyId), eq(customerId), eq(brandId)))
                .thenReturn(true);

        assertThat(new JdbcCustomerOrderComplaintEligibility(jdbcTemplate)
                .isOrderOwnedByCustomerAndBrand(orderId, companyId, customerId, brandId))
                .isTrue();
    }

    @Test
    void rejectsMissingCrossCompanyForeignCustomerCrossBrandOrDeletedOrderAsInaccessible() {
        UUID orderId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        when(jdbcTemplate.queryForObject(
                "SELECT to_regclass('public.orders') IS NOT NULL", Boolean.class))
                .thenReturn(true);
        when(jdbcTemplate.queryForObject(
                contains("ikal_company_id = ?"),
                eq(Boolean.class), eq(orderId), eq(companyId), eq(customerId), eq(brandId)))
                .thenReturn(false);

        assertThat(new JdbcCustomerOrderComplaintEligibility(jdbcTemplate)
                .isOrderOwnedByCustomerAndBrand(orderId, companyId, customerId, brandId))
                .isFalse();
    }
}
