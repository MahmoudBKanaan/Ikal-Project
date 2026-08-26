package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.dto.ManagementCustomerSummary;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.policy.CustomerManagementPermissionPolicy;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultCustomerManagementDetailServiceTest {
    @Mock private CustomerRepository customerRepository;
    @Mock private CustomerManagementPermissionPolicy permissionPolicy;
    @Mock private AuditService auditService;
    @Mock private Customer customer;

    private DefaultCustomerManagementDetailService service;
    private CurrentUser manager;
    private UUID customerId;

    @BeforeEach
    void setUp() {
        service = new DefaultCustomerManagementDetailService(
                customerRepository, permissionPolicy, auditService);
        manager = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "customer-manager",
                Set.of("customer.read"), Set.of());
        customerId = UUID.randomUUID();
    }

    @Test
    void returnsMaskedPhoneWithoutSensitiveRead() {
        Customer stored = new Customer(
                manager.ikalCompanyId(), null, "سارة العتيبي", "+966500000050", "sara@ikal.test");
        when(customerRepository.findByIdAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.of(stored));
        when(permissionPolicy.canReadSensitive(manager)).thenReturn(false);

        ManagementCustomerSummary summary = service.get(customerId, manager);

        assertThat(summary.fullName()).isEqualTo("سارة العتيبي");
        assertThat(summary.phone()).isEqualTo("********0050");
        assertThat(summary.email()).isEqualTo("sara@ikal.test");
        verify(permissionPolicy).requireRead(manager);
        verify(auditService, never()).recordCustomerSensitiveDataRead(
                any(), any(), any());
    }

    @Test
    void returnsFullPhoneWithSensitiveRead() throws Exception {
        Customer stored = new Customer(
                manager.ikalCompanyId(), null, "سارة العتيبي", "+966500000050", "sara@ikal.test");
        java.lang.reflect.Field id = stored.getClass().getSuperclass().getSuperclass()
                .getDeclaredField("id");
        id.setAccessible(true);
        id.set(stored, customerId);
        when(customerRepository.findByIdAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.of(stored));
        when(permissionPolicy.canReadSensitive(manager)).thenReturn(true);

        assertThat(service.get(customerId, manager).phone()).isEqualTo("+966500000050");
        verify(auditService).recordCustomerSensitiveDataRead(
                manager.ikalCompanyId(), manager.userId(), customerId);
    }

    @Test
    void concealsMissingAndCrossCompanyCustomers() {
        when(customerRepository.findByIdAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.get(customerId, manager))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        when(customerRepository.findByIdAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.of(customer));
        when(customer.getIkalCompanyId()).thenReturn(UUID.randomUUID());
        assertThatThrownBy(() -> service.get(customerId, manager))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(permissionPolicy, never()).canReadSensitive(manager);
    }
}
