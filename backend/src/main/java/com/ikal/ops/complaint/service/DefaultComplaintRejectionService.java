package com.ikal.ops.complaint.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.domain.ComplaintStatus;
import com.ikal.ops.complaint.dto.RejectComplaintCommand;
import com.ikal.ops.complaint.repository.ComplaintRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.time.Clock;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultComplaintRejectionService implements ComplaintRejectionService {
    private static final Set<ComplaintStatus> REJECTABLE_STATUSES = Set.of(
            ComplaintStatus.OPEN,
            ComplaintStatus.IN_REVIEW,
            ComplaintStatus.WAITING_CUSTOMER);

    private final ComplaintRepository complaintRepository;
    private final BrandRepository brandRepository;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final ComplaintStatusHistoryRecorder historyRecorder;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultComplaintRejectionService(
            ComplaintRepository complaintRepository,
            BrandRepository brandRepository,
            PermissionService permissionService,
            AuditService auditService,
            ComplaintStatusHistoryRecorder historyRecorder) {
        this(complaintRepository, brandRepository, permissionService,
                auditService, historyRecorder, Clock.systemUTC());
    }

    DefaultComplaintRejectionService(
            ComplaintRepository complaintRepository,
            BrandRepository brandRepository,
            PermissionService permissionService,
            AuditService auditService,
            ComplaintStatusHistoryRecorder historyRecorder,
            Clock clock) {
        this.complaintRepository = Objects.requireNonNull(
                complaintRepository, "complaintRepository is required");
        this.brandRepository = Objects.requireNonNull(
                brandRepository, "brandRepository is required");
        this.permissionService = Objects.requireNonNull(
                permissionService, "permissionService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.historyRecorder = Objects.requireNonNull(
                historyRecorder, "historyRecorder is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Override
    @Transactional
    public Complaint reject(
            UUID complaintId, RejectComplaintCommand command, CurrentUser user) {
        Objects.requireNonNull(complaintId, "complaintId is required");
        Objects.requireNonNull(command, "command is required");
        Objects.requireNonNull(user, "user is required");
        permissionService.require(user, "complaint.manage",
                RequiredScope.ikalCompany(user.ikalCompanyId()));
        String reason = ComplaintReasonValidation.requireReason(command.reason());
        Complaint complaint = complaintRepository.findByIdAndDeletedAtIsNull(complaintId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("complaint"));
        brandRepository.findAccessibleById(complaint.getBrandId())
                .filter(brand -> brand.belongsToIkalCompany(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("complaint"));
        if (ComplaintBrandAccess.requiresBrandScope(user)) {
            permissionService.require(user, "complaint.manage",
                    RequiredScope.brand(complaint.getBrandId()));
        }
        if (!REJECTABLE_STATUSES.contains(complaint.getStatus())) {
            throw new IllegalStateException("complaint cannot be rejected from current status");
        }
        ComplaintStatus previous = complaint.getStatus();
        complaint.transitionTo(ComplaintStatus.REJECTED, clock.instant());
        complaint.markUpdated(user.userId());
        Complaint saved = complaintRepository.save(complaint);
        historyRecorder.record(
                saved, previous, ComplaintStatus.REJECTED, user.userId(), reason, clock.instant());
        auditService.recordComplaintClosed(
                user.ikalCompanyId(), complaint.getBrandId(), user.userId(), complaintId,
                previous.name(), ComplaintStatus.REJECTED.name(), reason);
        return saved;
    }
}
