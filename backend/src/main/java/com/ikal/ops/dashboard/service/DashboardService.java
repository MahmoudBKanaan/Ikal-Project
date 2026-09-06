package com.ikal.ops.dashboard.service;

import com.ikal.ops.audit.repository.SecurityEventRepository;
import com.ikal.ops.complaint.repository.ComplaintRepository;
import com.ikal.ops.dashboard.dto.DashboardResponse;
import com.ikal.ops.dashboard.dto.DashboardScope;
import com.ikal.ops.hr.domain.HRRequestStatus;
import com.ikal.ops.hr.repository.HRRequestRepository;
import com.ikal.ops.inventory.repository.InventoryItemRepository;
import com.ikal.ops.purchasing.repository.PurchaseOrderRepository;
import com.ikal.ops.payroll.repository.PayrollRunRepository;
import com.ikal.ops.accounting.domain.JournalStatus;
import com.ikal.ops.accounting.repository.JournalEntryRepository;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import com.ikal.ops.recruitment.repository.JobApplicationRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.ScopeType;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {
    private static final UUID EMPTY_SCOPE_SENTINEL = new UUID(0L, 0L);
    private final OrderRepository orders;
    private final ComplaintRepository complaints;
    private final JobApplicationRepository applications;
    private final HRRequestRepository hrRequests;
    private final InventoryItemRepository inventoryItems;
    private final PurchaseOrderRepository purchaseOrders;
    private final PayrollRunRepository payrollRuns;
    private final JournalEntryRepository journals;
    private final SecurityEventRepository securityEvents;
    private final Clock clock;

    @Autowired
    public DashboardService(
            OrderRepository orders,
            ComplaintRepository complaints,
            JobApplicationRepository applications,
            HRRequestRepository hrRequests,
            InventoryItemRepository inventoryItems,
            PurchaseOrderRepository purchaseOrders,
            PayrollRunRepository payrollRuns,
            JournalEntryRepository journals,
            SecurityEventRepository securityEvents) {
        this(orders, complaints, applications, hrRequests, inventoryItems, purchaseOrders,
                payrollRuns, journals, securityEvents, Clock.systemUTC());
    }

    DashboardService(
            OrderRepository orders,
            ComplaintRepository complaints,
            JobApplicationRepository applications,
            HRRequestRepository hrRequests,
            InventoryItemRepository inventoryItems,
            PurchaseOrderRepository purchaseOrders,
            PayrollRunRepository payrollRuns,
            JournalEntryRepository journals,
            SecurityEventRepository securityEvents,
            Clock clock) {
        this.orders = Objects.requireNonNull(orders);
        this.complaints = Objects.requireNonNull(complaints);
        this.applications = Objects.requireNonNull(applications);
        this.hrRequests = Objects.requireNonNull(hrRequests);
        this.inventoryItems = Objects.requireNonNull(inventoryItems);
        this.purchaseOrders = Objects.requireNonNull(purchaseOrders);
        this.payrollRuns = Objects.requireNonNull(payrollRuns);
        this.journals = Objects.requireNonNull(journals);
        this.securityEvents = Objects.requireNonNull(securityEvents);
        this.clock = Objects.requireNonNull(clock);
    }

    @Transactional(readOnly = true)
    public DashboardResponse load(
            CurrentUser user, UUID legalEntityId, UUID brandId, UUID outletId, UUID kitchenId) {
        Objects.requireNonNull(user);
        requireGrantedScope(user, ScopeType.LEGAL_ENTITY, legalEntityId);
        requireGrantedScope(user, ScopeType.BRAND, brandId);
        requireGrantedScope(user, ScopeType.OUTLET, outletId);
        requireGrantedScope(user, ScopeType.KITCHEN, kitchenId);

        boolean companyWide = hasDirectScope(user, ScopeType.IKAL_COMPANY, user.ikalCompanyId());
        boolean orderVisible = companyWide
                || !user.allowedLegalEntityIds().isEmpty()
                || !user.allowedBrandIds().isEmpty()
                || !user.allowedOutletIds().isEmpty()
                || !user.allowedKitchenIds().isEmpty();
        boolean brandCompatible = outletId == null && kitchenId == null;
        boolean complaintVisible = companyWide
                || !user.allowedLegalEntityIds().isEmpty()
                || !user.allowedBrandIds().isEmpty();
        boolean companyOnly = companyWide && legalEntityId == null && brandId == null
                && outletId == null && kitchenId == null;
        boolean legalCompatible = brandId == null && outletId == null && kitchenId == null;
        boolean financeVisible = legalCompatible
                && (companyWide || !user.allowedLegalEntityIds().isEmpty());

        LinkedHashMap<String, Long> orderStages = user.hasPermission("orders.order.read") && orderVisible
                ? orderStages(user, legalEntityId, brandId, outletId, kitchenId, companyWide)
                : null;
        Long complaintCount = user.hasPermission("complaint.read") && brandCompatible && complaintVisible
                ? complaints.countUnresolvedForDashboard(user.ikalCompanyId(), legalEntityId, brandId,
                        companyWide, nonEmpty(user.allowedLegalEntityIds()),
                        nonEmpty(user.allowedBrandIds()))
                : null;
        Long applicationCount = user.hasPermission("recruitment.application.read") && companyOnly
                ? applications.countByIkalCompanyIdAndStatusInAndDeletedAtIsNull(
                        user.ikalCompanyId(),
                        EnumSet.of(
                                JobApplicationStatus.SUBMITTED,
                                JobApplicationStatus.UNDER_REVIEW,
                                JobApplicationStatus.SHORTLISTED,
                                JobApplicationStatus.INTERVIEW))
                : null;
        Long hrCount = user.hasPermission("hr.request.read") && companyOnly
                ? hrRequests.countByIkalCompanyIdAndStatusAndDeletedAtIsNull(
                        user.ikalCompanyId(), HRRequestStatus.PENDING)
                : null;
        Long inventoryCount = user.hasPermission("inventory.read") && companyOnly
                ? (long) inventoryItems.findAllByIkalCompanyIdAndDeletedAtIsNullOrderByNameEn(
                        user.ikalCompanyId()).size()
                : null;
        DashboardResponse.FinanceAggregate finance = financeVisible
                ? finance(user, legalEntityId, companyWide)
                : null;
        Long securityCount = user.hasPermission("audit.security.read") && companyOnly
                ? securityEvents.countByIkalCompanyIdAndResolvedAtIsNull(user.ikalCompanyId())
                : null;

        return new DashboardResponse(
                Instant.now(clock),
                new DashboardScope(user.ikalCompanyId(), legalEntityId, brandId, outletId, kitchenId),
                orderStages,
                complaintCount,
                applicationCount,
                hrCount,
                inventoryCount,
                finance,
                securityCount,
                quickActions(user, orderVisible, brandCompatible && complaintVisible,
                        companyOnly, financeVisible));
    }

    private LinkedHashMap<String, Long> orderStages(
            CurrentUser user, UUID legalEntityId, UUID brandId, UUID outletId, UUID kitchenId,
            boolean companyWide) {
        LinkedHashMap<String, Long> result = new LinkedHashMap<>();
        for (OrderStatus status : OrderStatus.values()) result.put(status.name(), 0L);
        orders.countDashboardByStatus(user.ikalCompanyId(), legalEntityId, brandId, outletId, kitchenId,
                        companyWide, nonEmpty(user.allowedLegalEntityIds()),
                        nonEmpty(user.allowedBrandIds()), nonEmpty(user.allowedOutletIds()),
                        nonEmpty(user.allowedKitchenIds()))
                .forEach(row -> result.put(((OrderStatus) row[0]).name(), (Long) row[1]));
        return result;
    }

    private static List<DashboardResponse.QuickAction> quickActions(
            CurrentUser user, boolean orderVisible, boolean complaintVisible,
            boolean companyOnly, boolean financeVisible) {
        return java.util.stream.Stream.of(
                        action(user, orderVisible, "orders.order.read", "orders", "/orders"),
                        action(user, complaintVisible, "complaint.read", "complaints", "/complaints"),
                        action(user, companyOnly, "recruitment.application.read", "applications", "/recruitment/applications"),
                        action(user, companyOnly, "hr.request.read", "hrRequests", "/hr/requests"),
                        action(user, companyOnly, "inventory.read", "inventory", "/inventory"),
                        action(user, financeVisible, "purchasing.read", "purchasing", "/purchasing"),
                        actionAny(user, financeVisible, List.of("payroll.run.read", "payroll.read"), "payroll", "/payroll"),
                        action(user, financeVisible, "accounting.read", "accounting", "/finance/accounting"),
                        action(user, companyOnly, "audit.security.read", "securityEvents", "/audit/security-events"))
                .filter(Objects::nonNull)
                .toList();
    }

    private static DashboardResponse.QuickAction action(
            CurrentUser user, boolean scopeCompatible, String permission, String code, String route) {
        return scopeCompatible && user.hasPermission(permission)
                ? new DashboardResponse.QuickAction(code, route, permission)
                : null;
    }

    private static DashboardResponse.QuickAction actionAny(
            CurrentUser user, boolean scopeCompatible, List<String> permissions,
            String code, String route) {
        if (!scopeCompatible) return null;
        return permissions.stream().filter(user::hasPermission).findFirst()
                .map(permission -> new DashboardResponse.QuickAction(code, route, permission))
                .orElse(null);
    }

    private DashboardResponse.FinanceAggregate finance(
            CurrentUser user, UUID legalEntityId, boolean companyWide) {
        Long purchasing = user.hasPermission("purchasing.read")
                ? purchaseOrders.findAllByIkalCompanyIdAndDeletedAtIsNullOrderByOrderDateDescOrderNumberDesc(
                        user.ikalCompanyId()).stream()
                        .filter(value -> inLegalScope(value.getLegalEntityId(), legalEntityId, user,
                                companyWide))
                        .count()
                : null;
        Long payroll = hasAnyPermission(user, "payroll.run.read", "payroll.read")
                ? payrollRuns.findAllByIkalCompanyIdAndDeletedAtIsNullOrderByPeriodStartDesc(
                        user.ikalCompanyId()).stream()
                        .filter(value -> inLegalScope(value.getLegalEntityId(), legalEntityId, user,
                                companyWide))
                        .count()
                : null;
        Long accounting = user.hasPermission("accounting.read")
                ? journals.findAllByIkalCompanyIdAndDeletedAtIsNullOrderByEntryDateDescEntryNumberDesc(
                        user.ikalCompanyId()).stream()
                        .filter(value -> value.getStatus() == JournalStatus.DRAFT)
                        .filter(value -> inLegalScope(value.getLegalEntityId(), legalEntityId, user,
                                companyWide))
                        .count()
                : null;
        return purchasing == null && payroll == null && accounting == null
                ? null
                : new DashboardResponse.FinanceAggregate(purchasing, payroll, accounting);
    }

    private static boolean inLegalScope(UUID resourceLegalEntityId, UUID selectedLegalEntityId,
            CurrentUser user, boolean companyWide) {
        if (selectedLegalEntityId != null) return selectedLegalEntityId.equals(resourceLegalEntityId);
        return companyWide || user.allowedLegalEntityIds().contains(resourceLegalEntityId);
    }

    private static boolean hasAnyPermission(CurrentUser user, String... permissions) {
        return java.util.Arrays.stream(permissions).anyMatch(user::hasPermission);
    }

    private static java.util.Set<UUID> nonEmpty(java.util.Set<UUID> values) {
        return values.isEmpty() ? java.util.Set.of(EMPTY_SCOPE_SENTINEL) : values;
    }

    private static void requireGrantedScope(CurrentUser user, ScopeType type, UUID id) {
        if (id != null && !hasDirectScope(user, type, id)) {
            throw new org.springframework.security.access.AccessDeniedException("Requested dashboard scope is not granted");
        }
    }

    private static boolean hasDirectScope(CurrentUser user, ScopeType type, UUID id) {
        return user.scopes().stream().anyMatch(scope -> scope.matches(type, id));
    }
}
