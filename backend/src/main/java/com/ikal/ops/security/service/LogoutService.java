package com.ikal.ops.security.service;

import com.ikal.ops.security.domain.RefreshToken;
import com.ikal.ops.security.dto.LogoutResponse;
import com.ikal.ops.security.repository.RefreshTokenRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Idempotently revokes a refresh token without disclosing whether it existed. */
@Service
public class LogoutService {
    private static final String LOGOUT_REASON = "LOGOUT";

    private final RefreshTokenRepository repository;
    private final RefreshTokenHashService hashService;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public LogoutService(RefreshTokenRepository repository, RefreshTokenHashService hashService) {
        this(repository, hashService, Clock.systemUTC());
    }

    LogoutService(RefreshTokenRepository repository, RefreshTokenHashService hashService, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository is required");
        this.hashService = Objects.requireNonNull(hashService, "hashService is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Transactional
    public LogoutResponse logout(String presentedRefreshToken) {
        String tokenHash = hashService.hash(presentedRefreshToken);
        Optional<RefreshToken> stored = repository.findLockedByTokenHash(tokenHash);
        if (stored.isEmpty() || stored.get().getRevokedAt() != null) {
            return new LogoutResponse(true);
        }

        RefreshToken token = stored.get();
        token.revoke(Instant.now(clock), LOGOUT_REASON);
        repository.save(token);
        return new LogoutResponse(true);
    }
}
