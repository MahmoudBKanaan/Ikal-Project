package com.ikal.ops.organization.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.organization.domain.IkalCompany;
import com.ikal.ops.organization.dto.CompanyResponse;
import com.ikal.ops.organization.dto.UpdateCompanyRequest;
import com.ikal.ops.organization.repository.IkalCompanyRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Production company update boundary for the authenticated Ikal tenant. */
@Service
public class CompanyUpdateService {

    private static final String MANAGE_PERMISSION = "organization.company.manage";

    private final IkalCompanyRepository repository;
    private final CurrentUserResolver currentUserResolver;
    private final PermissionService permissionService;
    private final AuditService auditService;

    public CompanyUpdateService(
            IkalCompanyRepository repository,
            CurrentUserResolver currentUserResolver,
            PermissionService permissionService,
            AuditService auditService) {
        this.repository = Objects.requireNonNull(repository, "repository is required");
        this.currentUserResolver = Objects.requireNonNull(currentUserResolver, "currentUserResolver is required");
        this.permissionService = Objects.requireNonNull(permissionService, "permissionService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
    }

    @Transactional
    public CompanyResponse updateCompany(UpdateCompanyRequest request) {
        Objects.requireNonNull(request, "request is required");
        CurrentUser user = currentUserResolver.currentUser();
        permissionService.require(
                user, MANAGE_PERMISSION, RequiredScope.ikalCompany(user.ikalCompanyId()));
        IkalCompany company = repository.findAccessibleById(user.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("company"));

        String previousNameEn = company.getNameEn();
        String previousNameAr = company.getNameAr();
        String previousTimezone = company.getTimezone();
        String previousCurrency = company.getDefaultCurrency();
        company.rename(request.nameEn(), request.nameAr());
        company.changeTimezone(request.timezone());
        company.changeDefaultCurrency(request.defaultCurrency());
        Set<String> changedFields = new TreeSet<>();
        if (!Objects.equals(previousNameEn, company.getNameEn())) changedFields.add("nameEn");
        if (!Objects.equals(previousNameAr, company.getNameAr())) changedFields.add("nameAr");
        if (!Objects.equals(previousTimezone, company.getTimezone())) changedFields.add("timezone");
        if (!Objects.equals(previousCurrency, company.getDefaultCurrency())) changedFields.add("defaultCurrency");
        if (changedFields.isEmpty()) {
            return toResponse(company);
        }

        IkalCompany saved = repository.save(company);
        auditService.recordCompanyUpdated(user.ikalCompanyId(), user.userId(), changedFields);
        return toResponse(saved);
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
