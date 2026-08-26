package com.ikal.ops.complaint.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.repository.ComplaintRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.repository.AppUserRepository;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultComplaintAssignmentService implements ComplaintAssignmentService {
    private final ComplaintRepository complaintRepository;
    private final BrandRepository brandRepository;
    private final AppUserRepository appUserRepository;
    private final PermissionService permissionService;
    private final AuditService auditService;

    public DefaultComplaintAssignmentService(
            ComplaintRepository complaintRepository,
            BrandRepository brandRepository,
            AppUserRepository appUserRepository,
            PermissionService permissionService,
            AuditService auditService) {
        this.complaintRepository = Objects.requireNonNull(
                complaintRepository, "complaintRepository is required");
        this.brandRepository = Objects.requireNonNull(
                brandRepository, "brandRepository is required");
        this.appUserRepository = Objects.requireNonNull(
                appUserRepository, "appUserRepository is required");
        this.permissionService = Objects.requireNonNull(
                permissionService, "permissionService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
    }

    @Override
    @Transactional
    public Complaint assign(UUID complaintId, UUID assigneeUserId, CurrentUser user) {
        Complaint complaint = accessibleComplaint(complaintId, user);
        UUID assigneeId = Objects.requireNonNull(assigneeUserId, "assigneeUserId is required");
        AppUser assignee = appUserRepository.findAccessibleById(
                        assigneeId, user.ikalCompanyId())
                .filter(candidate -> candidate.getStatus() == UserStatus.ACTIVE)
                .filter(candidate -> candidate.getUserType() == UserType.INTERNAL)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("assignee"));
        complaint.assignTo(assignee.getId());
        complaint.markUpdated(user.userId());
        Complaint saved = complaintRepository.save(complaint);
        audit(user, saved, "complaint.assigned");
        return saved;
    }

    @Override
    @Transactional
    public Complaint unassign(UUID complaintId, CurrentUser user) {
        Complaint complaint = accessibleComplaint(complaintId, user);
        complaint.unassign();
        complaint.markUpdated(user.userId());
        Complaint saved = complaintRepository.save(complaint);
        audit(user, saved, "complaint.unassigned");
        return saved;
    }

    private Complaint accessibleComplaint(UUID complaintId, CurrentUser user) {
        Objects.requireNonNull(complaintId, "complaintId is required");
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
        return complaint;
    }

    private void audit(CurrentUser user, Complaint complaint, String action) {
        String assignee = complaint.getAssignedTo() == null
                ? "null" : "\"" + complaint.getAssignedTo() + "\"";
        auditService.record(AuditCommand.of(
                user.ikalCompanyId(), null, complaint.getBrandId(), user.userId(),
                action, "COMPLAINT", complaint.getId())
                .withDetails("{\"assigneeUserId\":" + assignee + "}"));
    }
}
