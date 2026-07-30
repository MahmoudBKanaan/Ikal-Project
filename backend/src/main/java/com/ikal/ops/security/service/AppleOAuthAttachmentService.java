package com.ikal.ops.security.service;

import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.domain.UserIdentity;
import com.ikal.ops.security.dto.AppleOAuthAttachmentResponse;
import com.ikal.ops.security.repository.UserIdentityRepository;
import com.ikal.ops.security.mapper.AuthMapper;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Attaches a verified Apple mobile-app subject to the authenticated AppUser. */
@Service
public class AppleOAuthAttachmentService {
    private final CurrentUserResolver currentUserResolver;
    private final AppleIdentityVerifier verifier;
    private final UserIdentityRepository identityRepository;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public AppleOAuthAttachmentService(
            CurrentUserResolver currentUserResolver,
            AppleIdentityVerifier verifier,
            UserIdentityRepository identityRepository) {
        this(currentUserResolver, verifier, identityRepository, Clock.systemUTC());
    }

    AppleOAuthAttachmentService(
            CurrentUserResolver currentUserResolver,
            AppleIdentityVerifier verifier,
            UserIdentityRepository identityRepository,
            Clock clock) {
        this.currentUserResolver = Objects.requireNonNull(currentUserResolver, "currentUserResolver is required");
        this.verifier = Objects.requireNonNull(verifier, "verifier is required");
        this.identityRepository = Objects.requireNonNull(identityRepository, "identityRepository is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Transactional
    public AppleOAuthAttachmentResponse attach(String rawIdToken, String nonce) {
        CurrentUser currentUser = currentUserResolver.currentUser();
        AppleIdentity apple = verifier.verify(rawIdToken, nonce);
        Optional<UserIdentity> subjectOwner = identityRepository
                .findByProviderAndProviderSubject(LoginProvider.APPLE, apple.subject());
        if (subjectOwner.isPresent()) {
            UserIdentity existing = subjectOwner.get();
            if (!existing.getUserId().equals(currentUser.userId())) {
                throw new AccessDeniedException("Apple identity is already attached");
            }
            return AuthMapper.INSTANCE.toAppleAttachmentResponse(existing);
        }

        List<UserIdentity> identities = identityRepository.findByUserId(currentUser.userId());
        if (identities.stream().anyMatch(identity -> identity.getProvider() == LoginProvider.APPLE)) {
            throw new AccessDeniedException("User already has a different Apple identity");
        }

        UserIdentity attached = identityRepository.save(new UserIdentity(
                currentUser.userId(), LoginProvider.APPLE, apple.subject(), apple.email(),
                null, true, Instant.now(clock)));
        return AuthMapper.INSTANCE.toAppleAttachmentResponse(attached);
    }
}
