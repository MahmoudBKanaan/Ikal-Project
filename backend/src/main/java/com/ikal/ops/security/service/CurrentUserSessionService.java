package com.ikal.ops.security.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.organization.domain.IkalCompany;
import com.ikal.ops.organization.repository.IkalCompanyRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.dto.CurrentUserSessionResponse;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.repository.UserRoleRepository;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CurrentUserSessionService {

    private final AppUserRepository userRepository;
    private final IkalCompanyRepository companyRepository;
    private final UserRoleRepository userRoleRepository;

    public CurrentUserSessionService(
            AppUserRepository userRepository, IkalCompanyRepository companyRepository,
            UserRoleRepository userRoleRepository) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository is required");
        this.companyRepository = Objects.requireNonNull(companyRepository, "companyRepository is required");
        this.userRoleRepository = Objects.requireNonNull(userRoleRepository, "userRoleRepository is required");
    }

    @Transactional(readOnly = true)
    public CurrentUserSessionResponse load(CurrentUser currentUser) {
        Objects.requireNonNull(currentUser, "currentUser is required");
        AppUser user = userRepository.findAccessibleById(currentUser.userId(), currentUser.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("session"));
        IkalCompany company = companyRepository.findAccessibleById(currentUser.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("company"));
        return new CurrentUserSessionResponse(
                currentUser.userId(),
                currentUser.ikalCompanyId(),
                company.getNameEn(),
                company.getNameAr(),
                user.getUserType(),
                user.getStatus(),
                user.isMfaEnabled(),
                currentUser.hasPermission("system.dev.simulate")
                        && userRoleRepository.hasActiveDevSuperAdminRole(
                                currentUser.userId(), currentUser.ikalCompanyId()),
                currentUser.permissions(),
                currentUser.scopes());
    }
}
