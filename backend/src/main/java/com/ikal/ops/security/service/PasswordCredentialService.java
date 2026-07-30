package com.ikal.ops.security.service;

import com.ikal.ops.security.domain.PasswordCredential;
import com.ikal.ops.security.repository.PasswordCredentialRepository;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Creates and rotates local credentials while keeping raw passwords outside persistence. */
@Service
public class PasswordCredentialService {

    private final PasswordCredentialRepository repository;
    private final PasswordHashService passwordHashService;

    public PasswordCredentialService(
            PasswordCredentialRepository repository,
            PasswordHashService passwordHashService) {
        this.repository = Objects.requireNonNull(repository, "repository is required");
        this.passwordHashService = Objects.requireNonNull(passwordHashService, "passwordHashService is required");
    }

    @Transactional
    public void setPassword(UUID userId, String rawPassword, Instant changedAt, boolean forceReset) {
        UUID requiredUserId = Objects.requireNonNull(userId, "userId is required");
        Instant requiredChangedAt = Objects.requireNonNull(changedAt, "changedAt is required");
        String passwordHash = passwordHashService.hash(rawPassword);

        PasswordCredential credential = repository.findById(requiredUserId)
                .map(existing -> {
                    existing.changePasswordHash(passwordHash, requiredChangedAt, forceReset);
                    return existing;
                })
                .orElseGet(() -> new PasswordCredential(
                        requiredUserId, passwordHash, requiredChangedAt, forceReset));
        repository.save(credential);
    }

    @Transactional(readOnly = true)
    public boolean matches(UUID userId, String rawPassword) {
        UUID requiredUserId = Objects.requireNonNull(userId, "userId is required");
        return repository.findById(requiredUserId)
                .map(credential -> passwordHashService.matches(rawPassword, credential.getPasswordHash()))
                .orElse(false);
    }
}
