package com.ikal.ops.complaint.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.domain.ComplaintReply;
import com.ikal.ops.complaint.domain.ComplaintStatus;
import com.ikal.ops.complaint.dto.CreateComplaintReplyCommand;
import com.ikal.ops.complaint.event.CustomerVisibleComplaintReplyCreated;
import com.ikal.ops.complaint.repository.ComplaintReplyRepository;
import com.ikal.ops.complaint.repository.ComplaintRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultComplaintReplyService implements ComplaintReplyService {
    private final ComplaintRepository complaintRepository;
    private final ComplaintReplyRepository replyRepository;
    private final BrandRepository brandRepository;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final ApplicationEventPublisher eventPublisher;
    private final ComplaintStatusHistoryRecorder historyRecorder;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultComplaintReplyService(
            ComplaintRepository complaintRepository,
            ComplaintReplyRepository replyRepository,
            BrandRepository brandRepository,
            PermissionService permissionService,
            AuditService auditService,
            ApplicationEventPublisher eventPublisher,
            ComplaintStatusHistoryRecorder historyRecorder) {
        this(complaintRepository, replyRepository, brandRepository,
                permissionService, auditService, eventPublisher, historyRecorder, Clock.systemUTC());
    }

    DefaultComplaintReplyService(
            ComplaintRepository complaintRepository,
            ComplaintReplyRepository replyRepository,
            BrandRepository brandRepository,
            PermissionService permissionService,
            AuditService auditService,
            ApplicationEventPublisher eventPublisher,
            ComplaintStatusHistoryRecorder historyRecorder,
            Clock clock) {
        this.complaintRepository = Objects.requireNonNull(
                complaintRepository, "complaintRepository is required");
        this.replyRepository = Objects.requireNonNull(
                replyRepository, "replyRepository is required");
        this.brandRepository = Objects.requireNonNull(
                brandRepository, "brandRepository is required");
        this.permissionService = Objects.requireNonNull(
                permissionService, "permissionService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher is required");
        this.historyRecorder = Objects.requireNonNull(
                historyRecorder, "historyRecorder is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Override
    @Transactional
    public ComplaintReply reply(
            UUID complaintId, CreateComplaintReplyCommand command, CurrentUser user) {
        Objects.requireNonNull(complaintId, "complaintId is required");
        Objects.requireNonNull(command, "command is required");
        Objects.requireNonNull(user, "user is required");
        permissionService.require(user, "complaint.manage",
                RequiredScope.ikalCompany(user.ikalCompanyId()));
        Complaint complaint = complaintRepository.findByIdAndDeletedAtIsNull(complaintId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("complaint"));
        brandRepository.findAccessibleById(complaint.getBrandId())
                .filter(brand -> brand.belongsToIkalCompany(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("complaint"));
        if (ComplaintBrandAccess.requiresBrandScope(user)) {
            permissionService.require(user, "complaint.manage",
                    RequiredScope.brand(complaint.getBrandId()));
        }
        if (complaint.getStatus() == ComplaintStatus.RESOLVED
                || complaint.getStatus() == ComplaintStatus.REJECTED
                || complaint.getStatus() == ComplaintStatus.CLOSED) {
            throw new IllegalStateException("terminal complaint cannot be replied to");
        }
        ComplaintStatus previous = complaint.getStatus();
        ComplaintStatus next = command.customerVisible()
                ? ComplaintStatus.WAITING_CUSTOMER : ComplaintStatus.IN_REVIEW;
        Instant now = clock.instant();
        ComplaintReply reply = new ComplaintReply(
                complaintId, user.userId(), command.body(), command.customerVisible(), now);
        complaint.transitionTo(next, now);
        complaint.markUpdated(user.userId());
        ComplaintReply saved = replyRepository.save(reply);
        complaintRepository.save(complaint);
        historyRecorder.record(complaint, previous, next, user.userId(), null, now);
        auditService.recordComplaintReplied(
                user.ikalCompanyId(), complaint.getBrandId(), user.userId(), complaintId,
                previous.name(), next.name(), command.customerVisible());
        if (command.customerVisible() && complaint.getCustomerId() != null) {
            eventPublisher.publishEvent(new CustomerVisibleComplaintReplyCreated(
                    complaintId, complaint.getCustomerId(), user.userId(), now));
        }
        return saved;
    }
}
