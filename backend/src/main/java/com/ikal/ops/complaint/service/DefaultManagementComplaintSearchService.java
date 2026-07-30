package com.ikal.ops.complaint.service;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.common.search.ArabicSearchNormalizer;
import com.ikal.ops.complaint.dto.ManagementComplaintSearchCriteria;
import com.ikal.ops.complaint.dto.ManagementComplaintSummary;
import com.ikal.ops.complaint.repository.ComplaintRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class DefaultManagementComplaintSearchService
        implements ManagementComplaintSearchService {
    private final ComplaintRepository complaintRepository;
    private final PermissionService permissionService;

    public DefaultManagementComplaintSearchService(
            ComplaintRepository complaintRepository, PermissionService permissionService) {
        this.complaintRepository = Objects.requireNonNull(
                complaintRepository, "complaintRepository is required");
        this.permissionService = Objects.requireNonNull(
                permissionService, "permissionService is required");
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ManagementComplaintSummary> search(
            ManagementComplaintSearchCriteria criteria,
            PaginationRequest pagination,
            CurrentUser user) {
        Objects.requireNonNull(criteria, "criteria is required");
        Objects.requireNonNull(pagination, "pagination is required");
        Objects.requireNonNull(user, "user is required");
        ComplaintBrandAccess.requireSearch(
                permissionService, user, "complaint.read", criteria.brandId());
        String query = StringUtils.hasText(criteria.query())
                ? ArabicSearchNormalizer.normalizeForSearch(criteria.query()) : null;
        return PageResponse.from(complaintRepository.searchManagementComplaints(
                        user.ikalCompanyId(), criteria.brandId(), criteria.customerId(),
                        criteria.assignedTo(), criteria.category(), criteria.status(), query,
                        pagination.toPageable())
                .map(ManagementComplaintSummary::from));
    }
}
