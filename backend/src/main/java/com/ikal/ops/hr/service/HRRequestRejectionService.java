package com.ikal.ops.hr.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.hr.domain.HRRequest;
import com.ikal.ops.hr.domain.HRRequestHistory;
import com.ikal.ops.hr.domain.HRRequestStatus;
import com.ikal.ops.hr.dto.HRRequestResponse;
import com.ikal.ops.hr.repository.HRRequestRepository;
import com.ikal.ops.hr.repository.HRRequestHistoryRepository;
import com.ikal.ops.integration.domain.OutboxEvent;
import com.ikal.ops.integration.repository.OutboxEventRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Transactional management rejection boundary for basic HR requests. */
@Service
public class HRRequestRejectionService {
    private final HRRequestRepository requests;
    private final PermissionService permissions;
    private final AuditService audit;
    private final Clock clock;
    @Autowired private HRRequestHistoryRepository history;
    @Autowired private OutboxEventRepository outbox;

    @Autowired
    public HRRequestRejectionService(HRRequestRepository requests,
            PermissionService permissions, AuditService audit) {
        this(requests, permissions, audit, Clock.systemUTC());
    }

    HRRequestRejectionService(HRRequestRepository requests,
            PermissionService permissions, AuditService audit, Clock clock) {
        this.requests = Objects.requireNonNull(requests, "requests is required");
        this.permissions = Objects.requireNonNull(permissions, "permissions is required");
        this.audit = Objects.requireNonNull(audit, "audit is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Transactional
    public HRRequestResponse reject(UUID id, CurrentUser actor) {
        return reject(id, "Rejected by HR", actor);
    }

    @Transactional
    public HRRequestResponse reject(UUID id, String reason, CurrentUser actor) {
        Objects.requireNonNull(id, "request id is required");
        CurrentUser user = Objects.requireNonNull(actor, "actor is required");
        permissions.require(user, HRRequestApprovalService.MANAGE_PERMISSION,
                RequiredScope.ikalCompany(user.ikalCompanyId()));
        HRRequest request = requests.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                        id, user.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("hr_request"));
        HRRequestStatus from = request.getStatus();
        request.reject(user.userId(), reason, clock.instant());
        HRRequestHistory event = new HRRequestHistory(user.ikalCompanyId(), request.getId(),
                from, request.getStatus(), "REJECTED", user.userId(), reason, clock.instant());
        event.markCreated(user.userId());
        if (history != null) history.save(event);
        if (outbox != null) outbox.save(new OutboxEvent("HRRequest", request.getId(),
                "HR.RequestNotificationRequested", "{\"requestId\":\"" + request.getId()
                        + "\",\"status\":\"REJECTED\"}"));
        audit.record(AuditCommand.of(user.ikalCompanyId(), null, user.userId(),
                "hr.request.rejected", "HR_REQUEST", request.getId()));
        return new HRRequestResponse(request.getId(), request.getEmployeeId(), request.getType(),
                request.getTitle(), request.getDescription(), request.getStatus(),
                request.getReviewedBy(), request.getCreatedAt(), request.getReviewedAt());
    }
}
