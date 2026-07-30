package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.dto.CustomerExportResult;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.policy.CustomerManagementPermissionPolicy;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultCustomerExportServiceTest {
    @Mock private CustomerRepository customerRepository;
    @Mock private CustomerManagementPermissionPolicy permissionPolicy;
    @Mock private AuditService auditService;

    @Test
    void exportsOnlyAuthenticatedCompanyCustomersAndAuditsMetadata() {
        CurrentUser user = exporter();
        Customer customer = new Customer(
                user.ikalCompanyId(), null, "سارة، العتيبي", "+966500000060",
                "sara@example.com");
        when(customerRepository
                .findAllByIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtAscIdAsc(
                        user.ikalCompanyId()))
                .thenReturn(List.of(customer));
        when(permissionPolicy.canReadSensitive(user)).thenReturn(true);

        CustomerExportResult result = new DefaultCustomerExportService(
                customerRepository, permissionPolicy, auditService).exportCsv(user);

        String csv = new String(result.content(), StandardCharsets.UTF_8);
        assertThat(csv).contains("id,full_name,phone,email,status,created_at");
        assertThat(csv).contains("سارة، العتيبي", "+966500000060", "sara@example.com");
        assertThat(csv).doesNotContain("app_user_id", "ikal_company_id", "deleted_at");
        assertThat(result.recordCount()).isEqualTo(1);
        verify(permissionPolicy).requireExport(user);
        verify(permissionPolicy).canReadSensitive(user);
        verify(auditService).recordBulkExport(
                user.ikalCompanyId(), null, null, user.userId(), result.exportId(),
                "CUSTOMERS", "CSV", 1);
    }

    @Test
    void checksPermissionBeforeReadingCustomerRows() {
        CurrentUser user = exporter();
        when(customerRepository
                .findAllByIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtAscIdAsc(
                        user.ikalCompanyId()))
                .thenReturn(List.of());

        new DefaultCustomerExportService(
                customerRepository, permissionPolicy, auditService).exportCsv(user);

        InOrder order = inOrder(permissionPolicy, customerRepository, auditService);
        order.verify(permissionPolicy).requireExport(user);
        order.verify(permissionPolicy).canReadSensitive(user);
        order.verify(customerRepository)
                .findAllByIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtAscIdAsc(
                        user.ikalCompanyId());
        ArgumentCaptor<UUID> exportId = ArgumentCaptor.forClass(UUID.class);
        order.verify(auditService).recordBulkExport(
                org.mockito.ArgumentMatchers.eq(user.ikalCompanyId()),
                org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.isNull(),
                org.mockito.ArgumentMatchers.eq(user.userId()), exportId.capture(),
                org.mockito.ArgumentMatchers.eq("CUSTOMERS"),
                org.mockito.ArgumentMatchers.eq("CSV"), org.mockito.ArgumentMatchers.eq(0L));
        assertThat(exportId.getValue()).isNotNull();
    }

    @Test
    void masksPhoneInExportWithoutSensitiveReadPermission() {
        CurrentUser user = exporter();
        Customer customer = new Customer(
                user.ikalCompanyId(), null, "Customer", "+966500000061",
                "customer@example.com");
        when(customerRepository
                .findAllByIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtAscIdAsc(
                        user.ikalCompanyId()))
                .thenReturn(List.of(customer));
        when(permissionPolicy.canReadSensitive(user)).thenReturn(false);

        CustomerExportResult result = new DefaultCustomerExportService(
                customerRepository, permissionPolicy, auditService).exportCsv(user);

        String csv = new String(result.content(), StandardCharsets.UTF_8);
        assertThat(csv).contains("********0061");
        assertThat(csv).doesNotContain("+966500000061");
        verify(auditService).recordBulkExport(
                user.ikalCompanyId(), null, null, user.userId(), result.exportId(),
                "CUSTOMERS", "CSV", 1);
    }

    private static CurrentUser exporter() {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "customer-exporter",
                Set.of("crm.customer.export"), Set.of());
    }
}
