package com.ikal.ops.security.service;

import com.ikal.ops.audit.domain.SecurityEvent;
import com.ikal.ops.audit.repository.SecurityEventRepository;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.repository.AppUserRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Persists repeated-failure state and raises a security event when an account is locked. */
@Service
public class LoginFailureRiskService {
    private final AppUserRepository userRepository;
    private final SecurityEventRepository securityEventRepository;
    private final int maximumFailures;
    private final Duration lockDuration;

    public LoginFailureRiskService(
            AppUserRepository userRepository,
            SecurityEventRepository securityEventRepository,
            @Value("${ikal.auth.login-risk.maximum-failures:5}") int maximumFailures,
            @Value("${ikal.auth.login-risk.lock-duration:PT30M}") Duration lockDuration) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository is required");
        this.securityEventRepository = Objects.requireNonNull(securityEventRepository, "securityEventRepository is required");
        if (maximumFailures < 1) throw new IllegalArgumentException("maximumFailures must be positive");
        if (lockDuration == null || lockDuration.isZero() || lockDuration.isNegative()) {
            throw new IllegalArgumentException("lockDuration must be positive");
        }
        this.maximumFailures = maximumFailures;
        this.lockDuration = lockDuration;
    }

    @Transactional
    public boolean recordFailure(AppUser user, Instant failedAt) {
        Objects.requireNonNull(user, "user is required");
        boolean locked = user.recordFailedLogin(failedAt, maximumFailures, lockDuration);
        userRepository.save(user);
        if (locked) {
            securityEventRepository.save(new SecurityEvent(
                    user.getIkalCompanyId(), user.getId(), "auth.login.account_locked", "high"));
        }
        return locked;
    }
}
