package com.ikal.ops.hr.service;

import com.ikal.ops.hr.domain.HRRequestStatus;
import com.ikal.ops.hr.dto.HRRequestResponse;
import com.ikal.ops.hr.repository.HRRequestRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Company-scoped management listing for basic HR requests. */
@Service
public class HRRequestListingService {
    public static final String READ_PERMISSION = "hr.request.read";
    private final HRRequestRepository requests;
    private final PermissionService permissions;
    private final EmployeeExactScopeAuthorizer employeeScope;

    public HRRequestListingService(
            HRRequestRepository requests,
            PermissionService permissions,
            EmployeeExactScopeAuthorizer employeeScope) {
        this.requests = Objects.requireNonNull(requests, "requests is required");
        this.permissions = Objects.requireNonNull(permissions, "permissions is required");
        this.employeeScope = Objects.requireNonNull(employeeScope, "employeeScope is required");
    }

    @Transactional(readOnly = true)
    public List<HRRequestResponse> list(UUID employeeId, HRRequestStatus status,
            CurrentUser actor) {
        CurrentUser user = Objects.requireNonNull(actor, "actor is required");
        if (employeeId == null) {
            permissions.require(user, READ_PERMISSION,
                    RequiredScope.ikalCompany(user.ikalCompanyId()));
        } else {
            employeeScope.require(employeeId, user, READ_PERMISSION);
        }
        return requests.searchAccessible(user.ikalCompanyId(), employeeId, status).stream()
                .map(request -> new HRRequestResponse(request.getId(), request.getEmployeeId(),
                        request.getType(), request.getTitle(), request.getDescription(),
                        request.getStatus(), request.getReviewedBy(), request.getCreatedAt(),
                        request.getReviewedAt()))
                .toList();
    }
}
