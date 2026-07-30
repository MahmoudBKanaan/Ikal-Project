package com.ikal.ops.organization.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.organization.domain.IkalCompany;
import com.ikal.ops.organization.dto.CompanyResponse;
import com.ikal.ops.organization.repository.IkalCompanyRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Production company query boundary for the authenticated Ikal tenant. */
@Service
public class CompanyReadService {

    private static final String READ_PERMISSION = "organization.company.read";

    private final IkalCompanyRepository repository;
    private final CurrentUserResolver currentUserResolver;
    private final PermissionService permissionService;

    public CompanyReadService(
            IkalCompanyRepository repository,
            CurrentUserResolver currentUserResolver,
            PermissionService permissionService) {
        this.repository = Objects.requireNonNull(repository, "repository is required");
        this.currentUserResolver = Objects.requireNonNull(currentUserResolver, "currentUserResolver is required");
        this.permissionService = Objects.requireNonNull(permissionService, "permissionService is required");
    }

    @Transactional(readOnly = true)
    public CompanyResponse getCompany() {
        CurrentUser user = currentUserResolver.currentUser();
        permissionService.require(
                user, READ_PERMISSION, RequiredScope.ikalCompany(user.ikalCompanyId()));
        IkalCompany company = repository.findAccessibleById(user.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("company"));
        return toResponse(company);
    }

    private static CompanyResponse toResponse(IkalCompany company) {
        return new CompanyResponse(
                company.getId(),
                company.getNameEn(),
                company.getNameAr(),
                company.getCode(),
                company.getCountryCode(),
                company.getTimezone(),
                company.getDefaultCurrency(),
                company.getStatus());
    }
}
