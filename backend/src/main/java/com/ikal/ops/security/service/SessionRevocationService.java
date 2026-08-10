package com.ikal.ops.security.service;

import com.ikal.ops.security.dto.RevokeSessionsResponse;
import com.ikal.ops.security.domain.RefreshToken;
import com.ikal.ops.security.repository.RefreshTokenRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SessionRevocationService {
    private static final String USER_REVOCATION = "USER_REVOKED_ALL_SESSIONS";

    private final RefreshTokenRepository tokens;
    private final Clock clock;

    @Autowired
    public SessionRevocationService(RefreshTokenRepository tokens) {
        this(tokens, Clock.systemUTC());
    }

    SessionRevocationService(RefreshTokenRepository tokens, Clock clock) {
        this.tokens = Objects.requireNonNull(tokens);
        this.clock = Objects.requireNonNull(clock);
    }

    @Transactional
    public RevokeSessionsResponse revokeAll(UUID userId) {
        Instant revokedAt = Instant.now(clock);
        List<RefreshToken> active = tokens.findByUserIdAndRevokedAtIsNull(
                Objects.requireNonNull(userId, "userId is required"));
        active.forEach(token -> token.revoke(revokedAt, USER_REVOCATION));
        tokens.saveAll(active);
        return new RevokeSessionsResponse(active.size(), revokedAt);
    }
}
