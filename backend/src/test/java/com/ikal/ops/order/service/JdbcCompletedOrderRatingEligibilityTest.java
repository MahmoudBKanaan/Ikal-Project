package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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
class JdbcCompletedOrderRatingEligibilityTest {
    @Mock private JdbcTemplate jdbcTemplate;

    @Test
    void failsClosedWhenOrderTableIsNotYetAvailable() {
        when(jdbcTemplate.queryForObject(
                "SELECT to_regclass('public.orders') IS NOT NULL", Boolean.class))
                .thenReturn(false);

        boolean eligible = new JdbcCompletedOrderRatingEligibility(jdbcTemplate)
                .isCompletedOrderOwnedBy(
                        UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());

        assertThat(eligible).isFalse();
        verify(jdbcTemplate, never()).queryForObject(
                anyString(), eq(Boolean.class),
                org.mockito.ArgumentMatchers.<Object>any(),
                org.mockito.ArgumentMatchers.<Object>any(),
                org.mockito.ArgumentMatchers.<Object>any());
    }

    @Test
    void checksCompletedStatusOwnershipAndSoftDeleteWhenOrderTableExists() {
        UUID orderId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        when(jdbcTemplate.queryForObject(
                "SELECT to_regclass('public.orders') IS NOT NULL", Boolean.class))
                .thenReturn(true);
        when(jdbcTemplate.queryForObject(
                org.mockito.ArgumentMatchers.contains("status = 'COMPLETED'"),
                eq(Boolean.class), eq(orderId), eq(companyId), eq(customerId))).thenReturn(true);

        boolean eligible = new JdbcCompletedOrderRatingEligibility(jdbcTemplate)
                .isCompletedOrderOwnedBy(orderId, companyId, customerId);

        assertThat(eligible).isTrue();
    }

    @Test
    void rejectsNonCompletedCrossCompanyForeignCustomerMissingOrDeletedOrders() {
        UUID orderId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        when(jdbcTemplate.queryForObject(
                "SELECT to_regclass('public.orders') IS NOT NULL", Boolean.class))
                .thenReturn(true);
        when(jdbcTemplate.queryForObject(
                org.mockito.ArgumentMatchers.contains("ikal_company_id = ?"),
                eq(Boolean.class), eq(orderId), eq(companyId), eq(customerId)))
                .thenReturn(false);

        assertThat(new JdbcCompletedOrderRatingEligibility(jdbcTemplate)
                .isCompletedOrderOwnedBy(orderId, companyId, customerId))
                .isFalse();
    }
}
