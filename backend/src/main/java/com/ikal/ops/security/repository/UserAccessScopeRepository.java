package com.ikal.ops.security.repository;

import com.ikal.ops.security.domain.UserAccessScope;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserAccessScopeRepository extends JpaRepository<UserAccessScope, UUID> {

    List<UserAccessScope> findByUserId(UUID userId);

    Optional<UserAccessScope> findByUserIdAndAccessScopeId(UUID userId, UUID accessScopeId);

    Optional<UserAccessScope> findByUserIdAndAccessScopeIdAndDeletedAtIsNull(UUID userId, UUID accessScopeId);

    boolean existsByUserIdAndAccessScopeId(UUID userId, UUID accessScopeId);

    boolean existsByUserIdAndAccessScopeIdAndDeletedAtIsNull(UUID userId, UUID accessScopeId);
}
