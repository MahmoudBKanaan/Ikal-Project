package com.ikal.ops.security.service;

import com.ikal.ops.security.domain.PasswordResetToken;
import com.ikal.ops.security.domain.PasswordResetTokenStatus;
import com.ikal.ops.security.repository.PasswordResetTokenRepository;
import com.ikal.ops.security.exception.PasswordResetException;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Issues and consumes one-time reset tokens without persisting their raw values. */
@Service
public class PasswordResetTokenService {

    private final PasswordResetTokenRepository repository;
    private final RefreshTokenHashService hashService;

    public PasswordResetTokenService(
            PasswordResetTokenRepository repository,
            RefreshTokenHashService hashService) {
        this.repository = Objects.requireNonNull(repository, "repository is required");
        this.hashService = Objects.requireNonNull(hashService, "hashService is required");
    }

    @Transactional
    public PasswordResetToken issue(
            UUID userId,
            String rawToken,
            Instant issuedAt,
            Instant expiresAt,
            String requestIpAddress) {
        revokePending(userId, issuedAt);
        return repository.save(new PasswordResetToken(
                userId, hashService.hash(rawToken), issuedAt, expiresAt, requestIpAddress));
    }

    @Transactional
    public PasswordResetToken consume(String rawToken, Instant usedAt) {
        PasswordResetToken token = repository.findLockedByTokenHash(hashService.hash(rawToken))
                .orElseThrow(PasswordResetException::invalidOrExpired);
        if (token.getStatus() == PasswordResetTokenStatus.USED) {
            throw PasswordResetException.alreadyUsed();
        }
        if (!token.isUsableAt(usedAt)) {
            token.expire(usedAt);
            throw PasswordResetException.invalidOrExpired();
        }
        token.use(usedAt);
        return repository.save(token);
    }

    @Transactional
    public int expirePending(Instant now) {
        Instant cutoff = Objects.requireNonNull(now, "now is required");
        List<PasswordResetToken> expired = repository.findByStatusAndExpiresAtLessThanEqual(
                PasswordResetTokenStatus.PENDING, cutoff);
        expired.forEach(token -> token.expire(cutoff));
        repository.saveAll(expired);
        return expired.size();
    }

    private void revokePending(UUID userId, Instant revokedAt) {
        UUID requiredUserId = Objects.requireNonNull(userId, "userId is required");
        Instant timestamp = Objects.requireNonNull(revokedAt, "issuedAt is required");
        List<PasswordResetToken> pending =
                repository.findByUserIdAndStatus(requiredUserId, PasswordResetTokenStatus.PENDING);
        pending.forEach(token -> token.revoke(timestamp));
        repository.saveAll(pending);
    }
}
