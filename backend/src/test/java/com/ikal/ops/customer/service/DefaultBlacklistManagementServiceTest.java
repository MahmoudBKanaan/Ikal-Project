package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.BlacklistRecord;
import com.ikal.ops.customer.domain.BlacklistStatus;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.repository.BlacklistRecordRepository;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultBlacklistManagementServiceTest {
    @Mock private CustomerRepository customerRepository;
    @Mock private BlacklistRecordRepository blacklistRepository;
    @Mock private PermissionService permissionService;
    @Mock private AuditService auditService;
    @Mock private Customer customer;

    private DefaultBlacklistManagementService service;
    private CurrentUser manager;
    private UUID customerId;

    @BeforeEach
    void setUp() {
        customerId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        manager = new CurrentUser(UUID.randomUUID(), companyId, "manager",
                Set.of("customer.manage"), Set.of());
        service = new DefaultBlacklistManagementService(
                customerRepository, blacklistRepository, permissionService, auditService);
        org.mockito.Mockito.lenient().when(customer.getId()).thenReturn(customerId);
        org.mockito.Mockito.lenient().when(customer.getIkalCompanyId()).thenReturn(companyId);
    }

    @Test
    void createsActiveRecordUnderLockedCustomerAndAuditsWithoutReason() {
        when(customerRepository.findForUpdateById(customerId)).thenReturn(Optional.of(customer));
        when(blacklistRepository.existsByCustomerIdAndStatusAndDeletedAtIsNull(
                customerId, BlacklistStatus.ACTIVE)).thenReturn(false);
        when(blacklistRepository.saveAndFlush(any(BlacklistRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        BlacklistRecord record = service.create(customerId, "Repeated order fraud", manager);

        assertThat(record.getCustomerId()).isEqualTo(customerId);
        assertThat(record.getStatus()).isEqualTo(BlacklistStatus.ACTIVE);
        assertThat(record.getCreatedBy()).isEqualTo(manager.userId());
        verify(permissionService).require(manager, "customer.manage",
                RequiredScope.ikalCompany(manager.ikalCompanyId()));
        ArgumentCaptor<AuditCommand> audit = ArgumentCaptor.forClass(AuditCommand.class);
        verify(auditService).record(audit.capture());
        assertThat(audit.getValue().action()).isEqualTo("customer.blacklist.created");
        assertThat(audit.getValue().detailsJson()).isNull();
    }

    @Test
    void rejectsSecondActiveRecordWithoutSavingOrAuditing() {
        when(customerRepository.findForUpdateById(customerId)).thenReturn(Optional.of(customer));
        when(blacklistRepository.existsByCustomerIdAndStatusAndDeletedAtIsNull(
                customerId, BlacklistStatus.ACTIVE)).thenReturn(true);

        assertThatThrownBy(() -> service.create(customerId, "Another reason", manager))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("customer already has an active blacklist record");
        verify(blacklistRepository, never()).saveAndFlush(any());
        verify(auditService, never()).record(any());
    }

    @Test
    void liftsActiveRecordAndAuditsTransition() {
        UUID recordId = UUID.randomUUID();
        BlacklistRecord record = new BlacklistRecord(
                customerId, "Repeated abuse", UUID.randomUUID());
        when(blacklistRepository.findByIdAndDeletedAtIsNull(recordId))
                .thenReturn(Optional.of(record));
        when(customerRepository.findForUpdateById(customerId)).thenReturn(Optional.of(customer));
        when(blacklistRepository.save(record)).thenReturn(record);

        BlacklistRecord result = service.lift(recordId, manager);

        assertThat(result.getStatus()).isEqualTo(BlacklistStatus.LIFTED);
        assertThat(result.getUpdatedBy()).isEqualTo(manager.userId());
        ArgumentCaptor<AuditCommand> audit = ArgumentCaptor.forClass(AuditCommand.class);
        verify(auditService).record(audit.capture());
        assertThat(audit.getValue().action()).isEqualTo("customer.blacklist.lifted");
    }

    @Test
    void listsNewestFirstHistoryForCompanyCustomer() {
        BlacklistRecord record = new BlacklistRecord(
                customerId, "Reason", manager.userId());
        when(customerRepository.findByIdAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.of(customer));
        when(blacklistRepository.findAllByCustomerIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                customerId)).thenReturn(List.of(record));

        assertThat(service.list(customerId, manager)).containsExactly(record);
    }

    @Test
    void hidesCrossCompanyCustomerAndDoesNotReadBlacklist() {
        when(customerRepository.findByIdAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.of(customer));
        CurrentUser outsider = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "outsider",
                Set.of("customer.manage"), Set.of());

        assertThatThrownBy(() -> service.list(customerId, outsider))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(blacklistRepository, never())
                .findAllByCustomerIdAndDeletedAtIsNullOrderByCreatedAtDesc(any());
    }
}
