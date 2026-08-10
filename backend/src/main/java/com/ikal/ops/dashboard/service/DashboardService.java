package com.ikal.ops.dashboard.service;

import com.ikal.ops.audit.repository.SecurityEventRepository;
import com.ikal.ops.complaint.repository.ComplaintRepository;
import com.ikal.ops.dashboard.dto.DashboardResponse;
import com.ikal.ops.dashboard.dto.DashboardScope;
import com.ikal.ops.hr.domain.HRRequestStatus;
import com.ikal.ops.hr.repository.HRRequestRepository;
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
    private final OrderRepository orders;
    private final ComplaintRepository complaints;
    private final JobApplicationRepository applications;
    private final HRRequestRepository hrRequests;
    private final SecurityEventRepository securityEvents;
    private final Clock clock;

    @Autowired
    public DashboardService(
            OrderRepository orders,
            ComplaintRepository complaints,
            JobApplicationRepository applications,
            HRRequestRepository hrRequests,
            SecurityEventRepository securityEvents) {
        this(orders, complaints, applications, hrRequests, securityEvents, Clock.systemUTC());
    }

    DashboardService(
            OrderRepository orders,
            ComplaintRepository complaints,
            JobApplicationRepository applications,
            HRRequestRepository hrRequests,
            SecurityEventRepository securityEvents,
            Clock clock) {
        this.orders = Objects.requireNonNull(orders);
        this.complaints = Objects.requireNonNull(complaints);
        this.applications = Objects.requireNonNull(applications);
        this.hrRequests = Objects.requireNonNull(hrRequests);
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

        boolean brandCompatible = outletId == null && kitchenId == null;
        boolean companyOnly = legalEntityId == null && brandId == null && outletId == null && kitchenId == null;

        LinkedHashMap<String, Long> orderStages = user.hasPermission("orders.order.read")
                ? orderStages(user.ikalCompanyId(), legalEntityId, brandId, outletId, kitchenId)
                : null;
        Long complaintCount = user.hasPermission("complaint.read") && brandCompatible
                ? complaints.countUnresolvedForDashboard(user.ikalCompanyId(), brandId)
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
                securityCount,
                quickActions(user));
    }

    private LinkedHashMap<String, Long> orderStages(
            UUID companyId, UUID legalEntityId, UUID brandId, UUID outletId, UUID kitchenId) {
        LinkedHashMap<String, Long> result = new LinkedHashMap<>();
        for (OrderStatus status : OrderStatus.values()) result.put(status.name(), 0L);
        orders.countDashboardByStatus(companyId, legalEntityId, brandId, outletId, kitchenId)
                .forEach(row -> result.put(((OrderStatus) row[0]).name(), (Long) row[1]));
        return result;
    }

    private static List<DashboardResponse.QuickAction> quickActions(CurrentUser user) {
        return java.util.stream.Stream.of(
                        action(user, "orders.order.read", "orders", "/orders"),
                        action(user, "complaint.read", "complaints", "/complaints"),
                        action(user, "recruitment.application.read", "applications", "/recruitment/applications"),
                        action(user, "hr.request.read", "hrRequests", "/hr/requests"),
                        action(user, "audit.security.read", "securityEvents", "/audit/security-events"))
                .filter(Objects::nonNull)
                .toList();
    }

    private static DashboardResponse.QuickAction action(
            CurrentUser user, String permission, String code, String route) {
        return user.hasPermission(permission)
                ? new DashboardResponse.QuickAction(code, route, permission)
                : null;
    }

    private static void requireGrantedScope(CurrentUser user, ScopeType type, UUID id) {
        if (id != null && !user.hasScope(type, id)) {
            throw new org.springframework.security.access.AccessDeniedException("Requested dashboard scope is not granted");
        }
    }
}
