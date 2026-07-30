package com.ikal.ops.security.service;

import com.ikal.ops.security.domain.RefreshToken;
import com.ikal.ops.security.repository.RefreshTokenRepository;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Persists and resolves refresh tokens exclusively through their one-way hashes. */
@Service
public class RefreshTokenStoreService {

    private final RefreshTokenRepository repository;
    private final RefreshTokenHashService hashService;

    public RefreshTokenStoreService(
            RefreshTokenRepository repository,
            RefreshTokenHashService hashService) {
        this.repository = Objects.requireNonNull(repository, "repository is required");
        this.hashService = Objects.requireNonNull(hashService, "hashService is required");
    }

    @Transactional
    public RefreshToken store(
            UUID userId,
            String rawRefreshToken,
            UUID tokenFamilyId,
            Instant issuedAt,
            Instant expiresAt) {
        String tokenHash = hashService.hash(rawRefreshToken);
        return repository.save(new RefreshToken(userId, tokenHash, tokenFamilyId, issuedAt, expiresAt));
    }

    @Transactional(readOnly = true)
    public Optional<RefreshToken> find(String rawRefreshToken) {
        return repository.findByTokenHash(hashService.hash(rawRefreshToken));
    }

    @Transactional
    public void revoke(String rawRefreshToken, Instant revokedAt, String reason) {
        RefreshToken token = find(rawRefreshToken)
                .orElseThrow(() -> new IllegalArgumentException("Refresh token is not registered"));
        token.revoke(revokedAt, reason);
        repository.save(token);
    }
}
