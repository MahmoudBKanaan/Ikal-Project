package com.ikal.ops.security.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.dto.CurrentUserSessionResponse;
import com.ikal.ops.security.repository.AppUserRepository;
import java.util.Objects;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CurrentUserSessionService {

    private final AppUserRepository userRepository;

    public CurrentUserSessionService(AppUserRepository userRepository) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository is required");
    }

    @Transactional(readOnly = true)
    public CurrentUserSessionResponse load(CurrentUser currentUser) {
        Objects.requireNonNull(currentUser, "currentUser is required");
        AppUser user = userRepository.findAccessibleById(currentUser.userId(), currentUser.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("session"));
        if (user.getUserType() != UserType.INTERNAL) {
            throw new AccessDeniedException("IFM requires an INTERNAL identity");
        }
        return new CurrentUserSessionResponse(
                currentUser.userId(),
                currentUser.ikalCompanyId(),
                user.getUserType(),
                user.getStatus(),
                user.isMfaEnabled(),
                currentUser.permissions(),
                currentUser.scopes());
    }
}

