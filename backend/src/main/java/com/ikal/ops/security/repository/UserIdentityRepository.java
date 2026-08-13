package com.ikal.ops.security.repository;

import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.domain.UserIdentity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserIdentityRepository extends JpaRepository<UserIdentity, UUID> {

    Optional<UserIdentity> findByProviderAndProviderSubject(LoginProvider provider, String providerSubject);

    Optional<UserIdentity> findByProviderAndEmailIgnoreCaseAndVerifiedTrue(
            LoginProvider provider, String email);

    Optional<UserIdentity> findByProviderAndEmailIgnoreCase(LoginProvider provider, String email);

    boolean existsByUserIdAndProviderAndVerifiedTrue(UUID userId, LoginProvider provider);

    List<UserIdentity> findByUserId(UUID userId);
}
