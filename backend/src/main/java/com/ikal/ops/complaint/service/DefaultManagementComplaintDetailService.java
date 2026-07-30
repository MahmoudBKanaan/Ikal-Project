package com.ikal.ops.complaint.service;

import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.dto.ManagementComplaintSummary;
import com.ikal.ops.complaint.repository.ComplaintRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultManagementComplaintDetailService implements ManagementComplaintDetailService {
    private final ComplaintRepository complaintRepository;
    private final BrandRepository brandRepository;
    private final PermissionService permissionService;

    public DefaultManagementComplaintDetailService(
            ComplaintRepository complaintRepository,
            BrandRepository brandRepository,
            PermissionService permissionService) {
        this.complaintRepository = Objects.requireNonNull(complaintRepository);
        this.brandRepository = Objects.requireNonNull(brandRepository);
        this.permissionService = Objects.requireNonNull(permissionService);
    }

    @Override
    @Transactional(readOnly = true)
    public ManagementComplaintSummary get(UUID complaintId, CurrentUser user) {
        Objects.requireNonNull(complaintId, "complaintId is required");
        Objects.requireNonNull(user, "user is required");
        permissionService.require(user, "complaint.read",
                RequiredScope.ikalCompany(user.ikalCompanyId()));
        Complaint complaint = complaintRepository.findByIdAndDeletedAtIsNull(complaintId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("complaint"));
        brandRepository.findAccessibleById(complaint.getBrandId())
                .filter(brand -> brand.belongsToIkalCompany(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("complaint"));
        if (!user.allowedBrandIds().isEmpty()) {
            permissionService.require(user, "complaint.read",
                    RequiredScope.brand(complaint.getBrandId()));
        }
        return ManagementComplaintSummary.from(complaint);
    }
}
