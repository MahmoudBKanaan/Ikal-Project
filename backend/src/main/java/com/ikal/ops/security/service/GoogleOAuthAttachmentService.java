package com.ikal.ops.security.service;

import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.domain.UserIdentity;
import com.ikal.ops.security.dto.GoogleOAuthAttachmentResponse;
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

/** Attaches a verified Google subject to the already authenticated AppUser. */
@Service
public class GoogleOAuthAttachmentService {

    private final CurrentUserResolver currentUserResolver;
    private final GoogleIdentityVerifier verifier;
    private final UserIdentityRepository identityRepository;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public GoogleOAuthAttachmentService(
            CurrentUserResolver currentUserResolver,
            GoogleIdentityVerifier verifier,
            UserIdentityRepository identityRepository) {
        this(currentUserResolver, verifier, identityRepository, Clock.systemUTC());
    }

    GoogleOAuthAttachmentService(
            CurrentUserResolver currentUserResolver,
            GoogleIdentityVerifier verifier,
            UserIdentityRepository identityRepository,
            Clock clock) {
        this.currentUserResolver = Objects.requireNonNull(currentUserResolver, "currentUserResolver is required");
        this.verifier = Objects.requireNonNull(verifier, "verifier is required");
        this.identityRepository = Objects.requireNonNull(identityRepository, "identityRepository is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Transactional
    public GoogleOAuthAttachmentResponse attach(String rawIdToken) {
        CurrentUser currentUser = currentUserResolver.currentUser();
        GoogleIdentity google = verifier.verify(rawIdToken);

        Optional<UserIdentity> subjectOwner = identityRepository
                .findByProviderAndProviderSubject(LoginProvider.GOOGLE, google.subject());
        if (subjectOwner.isPresent()) {
            UserIdentity existing = subjectOwner.get();
            if (!existing.getUserId().equals(currentUser.userId())) {
                throw new AccessDeniedException("Google identity is already attached");
            }
            return AuthMapper.INSTANCE.toGoogleAttachmentResponse(existing);
        }

        List<UserIdentity> identities = identityRepository.findByUserId(currentUser.userId());
        if (identities.stream().anyMatch(identity -> identity.getProvider() == LoginProvider.GOOGLE)) {
            throw new AccessDeniedException("User already has a different Google identity");
        }

        UserIdentity attached = identityRepository.save(new UserIdentity(
                currentUser.userId(), LoginProvider.GOOGLE, google.subject(), google.email(),
                null, true, Instant.now(clock)));
        return AuthMapper.INSTANCE.toGoogleAttachmentResponse(attached);
    }
}
