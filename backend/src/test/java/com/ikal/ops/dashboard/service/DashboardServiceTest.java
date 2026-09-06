package com.ikal.ops.dashboard.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.accounting.domain.JournalEntry;
import com.ikal.ops.accounting.domain.JournalStatus;
import com.ikal.ops.accounting.repository.JournalEntryRepository;
import com.ikal.ops.audit.repository.SecurityEventRepository;
import com.ikal.ops.complaint.repository.ComplaintRepository;
import com.ikal.ops.dashboard.dto.DashboardResponse;
import com.ikal.ops.hr.domain.HRRequestStatus;
import com.ikal.ops.hr.repository.HRRequestRepository;
import com.ikal.ops.inventory.domain.InventoryItem;
import com.ikal.ops.inventory.repository.InventoryItemRepository;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.payroll.domain.PayrollRun;
import com.ikal.ops.payroll.repository.PayrollRunRepository;
import com.ikal.ops.purchasing.domain.PurchaseOrder;
import com.ikal.ops.purchasing.repository.PurchaseOrderRepository;
import com.ikal.ops.recruitment.repository.JobApplicationRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DashboardServiceTest {
    private final UUID companyId = UUID.randomUUID();
    private final UUID legalA = UUID.randomUUID();
    private final UUID legalB = UUID.randomUUID();
    private final OrderRepository orders = mock(OrderRepository.class);
    private final ComplaintRepository complaints = mock(ComplaintRepository.class);
    private final JobApplicationRepository applications = mock(JobApplicationRepository.class);
    private final HRRequestRepository hrRequests = mock(HRRequestRepository.class);
    private final InventoryItemRepository inventory = mock(InventoryItemRepository.class);
    private final PurchaseOrderRepository purchasing = mock(PurchaseOrderRepository.class);
    private final PayrollRunRepository payroll = mock(PayrollRunRepository.class);
    private final JournalEntryRepository journals = mock(JournalEntryRepository.class);
    private final SecurityEventRepository security = mock(SecurityEventRepository.class);
    private DashboardService service;

    @BeforeEach
    void setUp() {
        service = new DashboardService(orders, complaints, applications, hrRequests, inventory,
                purchasing, payroll, journals, security,
                Clock.fixed(Instant.parse("2030-01-01T00:00:00Z"), ZoneOffset.UTC));
        when(orders.countDashboardByStatus(
                org.mockito.ArgumentMatchers.eq(companyId),
                org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.isNull(),
                org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.isNull(),
                org.mockito.ArgumentMatchers.anyBoolean(), org.mockito.ArgumentMatchers.anySet(),
                org.mockito.ArgumentMatchers.anySet(), org.mockito.ArgumentMatchers.anySet(),
                org.mockito.ArgumentMatchers.anySet()))
                .thenReturn(java.util.Collections.singletonList(
                        new Object[] {OrderStatus.PREPARING, 3L}));
        when(complaints.countUnresolvedForDashboard(
                org.mockito.ArgumentMatchers.eq(companyId),
                org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.isNull(),
                org.mockito.ArgumentMatchers.eq(true), org.mockito.ArgumentMatchers.anySet(),
                org.mockito.ArgumentMatchers.anySet())).thenReturn(2L);
        when(applications.countByIkalCompanyIdAndStatusInAndDeletedAtIsNull(
                org.mockito.ArgumentMatchers.eq(companyId), org.mockito.ArgumentMatchers.anySet()))
                .thenReturn(4L);
        when(hrRequests.countByIkalCompanyIdAndStatusAndDeletedAtIsNull(
                companyId, HRRequestStatus.PENDING)).thenReturn(5L);
        when(security.countByIkalCompanyIdAndResolvedAtIsNull(companyId)).thenReturn(6L);
    }

    @Test
    void reconcilesEveryAuthorizedCardWithItsServerSideSourceAggregate() {
        List<InventoryItem> inventorySource = List.of(
                mock(InventoryItem.class), mock(InventoryItem.class));
        List<PurchaseOrder> purchasingSource = List.of(
                purchaseOrder(legalA), purchaseOrder(legalB));
        List<PayrollRun> payrollSource = List.of(payrollRun(legalA));
        List<JournalEntry> journalSource = List.of(
                journal(legalA, JournalStatus.DRAFT), journal(legalA, JournalStatus.POSTED));
        when(inventory.findAllByIkalCompanyIdAndDeletedAtIsNullOrderByNameEn(companyId))
                .thenReturn(inventorySource);
        when(purchasing.findAllByIkalCompanyIdAndDeletedAtIsNullOrderByOrderDateDescOrderNumberDesc(companyId))
                .thenReturn(purchasingSource);
        when(payroll.findAllByIkalCompanyIdAndDeletedAtIsNullOrderByPeriodStartDesc(companyId))
                .thenReturn(payrollSource);
        when(journals.findAllByIkalCompanyIdAndDeletedAtIsNullOrderByEntryDateDescEntryNumberDesc(companyId))
                .thenReturn(journalSource);

        DashboardResponse result = service.load(user(Set.of(
                "orders.order.read", "complaint.read", "recruitment.application.read",
                "hr.request.read", "inventory.read", "purchasing.read", "payroll.run.read",
                "accounting.read", "audit.security.read"),
                Set.of(new ResolvedScope(ScopeType.IKAL_COMPANY, companyId))),
                null, null, null, null);

        assertThat(result.generatedAt()).isEqualTo(Instant.parse("2030-01-01T00:00:00Z"));
        assertThat(result.orderStages().values().stream().mapToLong(Long::longValue).sum())
                .isEqualTo(3L);
        assertThat(result.unresolvedComplaints()).isEqualTo(2L);
        assertThat(result.openApplications()).isEqualTo(4L);
        assertThat(result.pendingHrRequests()).isEqualTo(5L);
        assertThat(result.inventoryItems()).isEqualTo(2L);
        assertThat(result.finance()).isEqualTo(new DashboardResponse.FinanceAggregate(2L, 1L, 1L));
        assertThat(result.unresolvedSecurityAlerts()).isEqualTo(6L);
    }

    @Test
    void accountWithoutAnAssignedBusinessScopeSeesNoDashboardDataOrActions() {
        DashboardResponse result = service.load(user(Set.of("orders.order.read"), Set.of()),
                null, null, null, null);

        assertThat(result.orderStages()).isNull();
        assertThat(result.unresolvedComplaints()).isNull();
        assertThat(result.openApplications()).isNull();
        assertThat(result.pendingHrRequests()).isNull();
        assertThat(result.inventoryItems()).isNull();
        assertThat(result.finance()).isNull();
        assertThat(result.unresolvedSecurityAlerts()).isNull();
        assertThat(result.quickActions()).isEmpty();
        verify(orders, never()).countDashboardByStatus(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyBoolean(),
                org.mockito.ArgumentMatchers.anySet(), org.mockito.ArgumentMatchers.anySet(),
                org.mockito.ArgumentMatchers.anySet(), org.mockito.ArgumentMatchers.anySet());
        verify(inventory, never()).findAllByIkalCompanyIdAndDeletedAtIsNullOrderByNameEn(companyId);
        verify(purchasing, never())
                .findAllByIkalCompanyIdAndDeletedAtIsNullOrderByOrderDateDescOrderNumberDesc(companyId);
    }

    @Test
    void narrowBrandScopeNeverLoadsCompanyWideOrLegalEntityAggregates() {
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(Set.of(
                "orders.order.read", "complaint.read", "recruitment.application.read",
                "hr.request.read", "inventory.read", "purchasing.read", "payroll.run.read",
                "accounting.read", "audit.security.read"),
                Set.of(new ResolvedScope(ScopeType.BRAND, brandId)));
        when(orders.countDashboardByStatus(
                org.mockito.ArgumentMatchers.eq(companyId),
                org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.eq(brandId),
                org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.isNull(),
                org.mockito.ArgumentMatchers.eq(false), org.mockito.ArgumentMatchers.anySet(),
                org.mockito.ArgumentMatchers.anySet(), org.mockito.ArgumentMatchers.anySet(),
                org.mockito.ArgumentMatchers.anySet()))
                .thenReturn(java.util.Collections.singletonList(
                        new Object[] {OrderStatus.READY, 1L}));
        when(complaints.countUnresolvedForDashboard(
                org.mockito.ArgumentMatchers.eq(companyId),
                org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.eq(brandId),
                org.mockito.ArgumentMatchers.eq(false), org.mockito.ArgumentMatchers.anySet(),
                org.mockito.ArgumentMatchers.anySet())).thenReturn(1L);

        DashboardResponse result = service.load(user, null, brandId, null, null);

        assertThat(result.orderStages().get(OrderStatus.READY.name())).isEqualTo(1L);
        assertThat(result.unresolvedComplaints()).isEqualTo(1L);
        assertThat(result.openApplications()).isNull();
        assertThat(result.pendingHrRequests()).isNull();
        assertThat(result.inventoryItems()).isNull();
        assertThat(result.finance()).isNull();
        assertThat(result.unresolvedSecurityAlerts()).isNull();
        assertThat(result.quickActions()).extracting(DashboardResponse.QuickAction::code)
                .containsExactly("orders", "complaints");
        verify(applications, never())
                .countByIkalCompanyIdAndStatusInAndDeletedAtIsNull(
                        org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anySet());
        verify(hrRequests, never()).countByIkalCompanyIdAndStatusAndDeletedAtIsNull(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
        verify(inventory, never()).findAllByIkalCompanyIdAndDeletedAtIsNullOrderByNameEn(companyId);
        verify(purchasing, never())
                .findAllByIkalCompanyIdAndDeletedAtIsNullOrderByOrderDateDescOrderNumberDesc(companyId);
        verify(payroll, never())
                .findAllByIkalCompanyIdAndDeletedAtIsNullOrderByPeriodStartDesc(companyId);
        verify(journals, never())
                .findAllByIkalCompanyIdAndDeletedAtIsNullOrderByEntryDateDescEntryNumberDesc(companyId);
        verify(security, never()).countByIkalCompanyIdAndResolvedAtIsNull(companyId);
    }

    @Test
    void rejectsARequestedScopeThatIsNotDirectlyAssignedEvenForExecutivePermission() {
        CurrentUser user = user(Set.of("orders.order.read", "analytics.executive.read"),
                Set.of(new ResolvedScope(ScopeType.LEGAL_ENTITY, legalA)));

        assertThatThrownBy(() -> service.load(user, legalB, null, null, null))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class)
                .hasMessageContaining("scope is not granted");

        verify(orders, never()).countDashboardByStatus(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyBoolean(),
                org.mockito.ArgumentMatchers.anySet(), org.mockito.ArgumentMatchers.anySet(),
                org.mockito.ArgumentMatchers.anySet(), org.mockito.ArgumentMatchers.anySet());
    }

    @Test
    void recomputesLegalEntityFinanceCountsAcrossScopeChanges() {
        List<PurchaseOrder> purchasingSource = List.of(
                purchaseOrder(legalA), purchaseOrder(legalA), purchaseOrder(legalB));
        when(purchasing.findAllByIkalCompanyIdAndDeletedAtIsNullOrderByOrderDateDescOrderNumberDesc(companyId))
                .thenReturn(purchasingSource);
        CurrentUser user = user(Set.of("purchasing.read"), Set.of(
                new ResolvedScope(ScopeType.LEGAL_ENTITY, legalA),
                new ResolvedScope(ScopeType.LEGAL_ENTITY, legalB)));

        DashboardResponse before = service.load(user, legalA, null, null, null);
        DashboardResponse after = service.load(user, legalB, null, null, null);

        assertThat(before.finance().purchaseOrders()).isEqualTo(2L);
        assertThat(after.finance().purchaseOrders()).isEqualTo(1L);
        assertThat(before.scope().legalEntityId()).isEqualTo(legalA);
        assertThat(after.scope().legalEntityId()).isEqualTo(legalB);
    }

    private CurrentUser user(Set<String> permissions, Set<ResolvedScope> scopes) {
        return new CurrentUser(UUID.randomUUID(), companyId, "dashboard-test", permissions, scopes);
    }

    private static PurchaseOrder purchaseOrder(UUID legalEntityId) {
        PurchaseOrder value = mock(PurchaseOrder.class);
        when(value.getLegalEntityId()).thenReturn(legalEntityId);
        return value;
    }

    private static PayrollRun payrollRun(UUID legalEntityId) {
        PayrollRun value = mock(PayrollRun.class);
        when(value.getLegalEntityId()).thenReturn(legalEntityId);
        return value;
    }

    private static JournalEntry journal(UUID legalEntityId, JournalStatus status) {
        JournalEntry value = mock(JournalEntry.class);
        when(value.getLegalEntityId()).thenReturn(legalEntityId);
        when(value.getStatus()).thenReturn(status);
        return value;
    }
}
