package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.BlacklistOrderContext;
import com.ikal.ops.customer.domain.BlacklistReasonCode;
import com.ikal.ops.customer.domain.BlacklistRecord;
import com.ikal.ops.customer.domain.BlacklistStatus;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.dto.BlacklistWriteRequest;
import com.ikal.ops.customer.repository.BlacklistRecordRepository;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.repository.AppUserRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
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
    private static final Instant NOW = Instant.parse("2026-08-23T12:00:00Z");

    @Mock private CustomerRepository customerRepository;
    @Mock private AppUserRepository appUserRepository;
    @Mock private BlacklistRecordRepository blacklistRepository;
    @Mock private PermissionService permissionService;
    @Mock private AuditService auditService;
    @Mock private Customer customer;
    @Mock private AppUser appUser;

    private DefaultBlacklistManagementService service;
    private CurrentUser manager;
    private UUID customerId;
    private UUID companyId;
    private UUID brandId;

    @BeforeEach
    void setUp() {
        customerId = UUID.randomUUID();
        companyId = UUID.randomUUID();
        brandId = UUID.randomUUID();
        manager = new CurrentUser(
                UUID.randomUUID(),
                companyId,
                "manager",
                Set.of("blacklist.manage"),
                Set.of(new ResolvedScope(ScopeType.BRAND, brandId)));
        service = new DefaultBlacklistManagementService(
                customerRepository,
                appUserRepository,
                blacklistRepository,
                permissionService,
                auditService,
                Clock.fixed(NOW, ZoneOffset.UTC));
        org.mockito.Mockito.lenient().when(customer.getId()).thenReturn(customerId);
        org.mockito.Mockito.lenient().when(customer.getIkalCompanyId()).thenReturn(companyId);
        org.mockito.Mockito.lenient()
                .when(permissionService.hasPermission(any(), any(), any()))
                .thenReturn(true);
    }

    @Test
    void createsDraftCaseUnderExactBrandScopeAndAudits() {
        when(customerRepository.findByIdAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.of(customer));
        when(blacklistRepository.saveAndFlush(any(BlacklistRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        BlacklistRecord record = service.create(writeRequest(ScopeType.BRAND, brandId), manager);

        assertThat(record.getCustomerId()).isEqualTo(customerId);
        assertThat(record.getStatus()).isEqualTo(BlacklistStatus.DRAFT);
        assertThat(record.getScopeType()).isEqualTo(ScopeType.BRAND);
        assertThat(record.getScopeId()).isEqualTo(brandId);
        verify(permissionService).requireAny(
                manager,
                List.of("blacklist.manage", "customer.manage"),
                RequiredScope.brand(brandId));
        ArgumentCaptor<AuditCommand> audit = ArgumentCaptor.forClass(AuditCommand.class);
        verify(auditService).record(audit.capture());
        assertThat(audit.getValue().action()).isEqualTo("customer.blacklist.created");
    }

    @Test
    void resolvesActorEmailsOnlyWithinTheManagersCompany() {
        UUID actorId = UUID.randomUUID();
        UUID otherCompanyActorId = UUID.randomUUID();
        AppUser otherCompanyUser = org.mockito.Mockito.mock(AppUser.class);
        when(appUserRepository.findAllById(List.of(actorId, otherCompanyActorId)))
                .thenReturn(List.of(appUser, otherCompanyUser));
        when(appUser.getId()).thenReturn(actorId);
        when(appUser.getIkalCompanyId()).thenReturn(companyId);
        when(appUser.getEmail()).thenReturn("reviewer@ikal.test");
        when(otherCompanyUser.getIkalCompanyId()).thenReturn(UUID.randomUUID());

        Map<UUID, String> emails = service.userEmails(
                List.of(actorId, otherCompanyActorId), manager);

        assertThat(emails).containsOnlyKeys(actorId);
        assertThat(emails.get(actorId)).isEqualTo("reviewer@ikal.test");
    }

    @Test
    void resolvesCustomerIdentityForBlacklistCardsWithinTheAuthenticatedCompany() {
        when(customer.getFullName()).thenReturn("Amina Saleh");
        when(customer.getEmail()).thenReturn("amina@example.test");
        when(customerRepository.findAllById(Set.of(customerId))).thenReturn(List.of(customer));

        assertThat(service.customerIdentities(Set.of(customerId), manager))
                .containsExactlyEntriesOf(java.util.Map.of(
                        customerId,
                        new BlacklistCustomerIdentity("Amina Saleh", "amina@example.test")));
    }

    @Test
    void activateExpireAndRestoreChangeOrderingEligibilityForExactScopeOnly() {
        UUID recordId = UUID.randomUUID();
        BlacklistRecord record = new BlacklistRecord(
                customerId,
                "Repeated abuse case",
                ScopeType.BRAND,
                brandId,
                BlacklistReasonCode.FRAUD,
                "Repeated abuse",
                "Chargeback evidence",
                null,
                null,
                UUID.randomUUID());
        when(blacklistRepository.findByIdAndDeletedAtIsNull(recordId)).thenReturn(Optional.of(record));
        when(customerRepository.findByIdAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.of(customer));
        when(blacklistRepository.existsByCustomerIdAndScopeTypeAndScopeIdAndStatusAndDeletedAtIsNull(
                customerId, ScopeType.BRAND, brandId, BlacklistStatus.ACTIVE))
                .thenReturn(false);
        when(blacklistRepository.save(record)).thenReturn(record);
        when(blacklistRepository.findAllByCustomerIdAndStatusAndDeletedAtIsNull(
                customerId, BlacklistStatus.ACTIVE))
                .thenAnswer(invocation -> record.getStatus() == BlacklistStatus.ACTIVE
                        ? List.of(record)
                        : List.of());

        BlacklistOrderContext matching = new BlacklistOrderContext(
                companyId, null, brandId, null, null, UUID.randomUUID());
        BlacklistOrderContext otherBrand = new BlacklistOrderContext(
                companyId, null, UUID.randomUUID(), null, null, matching.salesChannelId());

        service.activate(recordId, "Activate after review", manager);
        assertThat(record.getStatus()).isEqualTo(BlacklistStatus.ACTIVE);
        service.requireEligibleToOrder(customerId, otherBrand, manager);
        assertThatThrownBy(() -> service.requireEligibleToOrder(customerId, matching, manager))
                .isInstanceOf(BusinessRuleException.class);

        service.restore(recordId, "Restore after appeal", manager);
        assertThat(record.getStatus()).isEqualTo(BlacklistStatus.LIFTED);
        when(blacklistRepository.findAllByCustomerIdAndStatusAndDeletedAtIsNull(
                customerId, BlacklistStatus.ACTIVE))
                .thenReturn(List.of());
        service.requireEligibleToOrder(customerId, matching, manager);
    }

    @Test
    void concealsCrossCompanyCustomerAndDoesNotReadBlacklist() {
        when(customerRepository.findByIdAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.of(customer));
        CurrentUser outsider = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "outsider",
                Set.of("blacklist.manage"), Set.of());

        assertThatThrownBy(() -> service.list(customerId, outsider))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(blacklistRepository, never())
                .findAllByCustomerIdAndDeletedAtIsNullOrderByCreatedAtDesc(any());
    }

    @Test
    void rejectsActivateWhenExactScopeAlreadyHasActiveCase() {
        UUID recordId = UUID.randomUUID();
        BlacklistRecord record = new BlacklistRecord(
                customerId,
                "Repeated abuse case",
                ScopeType.BRAND,
                brandId,
                BlacklistReasonCode.FRAUD,
                "Repeated abuse",
                "Evidence",
                null,
                null,
                UUID.randomUUID());
        when(blacklistRepository.findByIdAndDeletedAtIsNull(recordId)).thenReturn(Optional.of(record));
        when(customerRepository.findByIdAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.of(customer));
        when(blacklistRepository.existsByCustomerIdAndScopeTypeAndScopeIdAndStatusAndDeletedAtIsNull(
                customerId, ScopeType.BRAND, brandId, BlacklistStatus.ACTIVE))
                .thenReturn(true);

        assertThatThrownBy(() -> service.activate(recordId, "Activate", manager))
                .isInstanceOf(BusinessRuleException.class);
        verify(blacklistRepository, never()).save(any());
    }

    private BlacklistWriteRequest writeRequest(ScopeType scopeType, UUID scopeId) {
        return new BlacklistWriteRequest(
                customerId,
                "Repeated order fraud case",
                scopeType,
                scopeId,
                BlacklistReasonCode.FRAUD,
                "Repeated order fraud",
                "Signed investigation note",
                null,
                null);
    }
}
