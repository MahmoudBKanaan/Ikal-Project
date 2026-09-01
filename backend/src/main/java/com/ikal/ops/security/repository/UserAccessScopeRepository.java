package com.ikal.ops.security.repository;

import com.ikal.ops.security.ScopeType;
import com.ikal.ops.security.domain.UserAccessScope;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserAccessScopeRepository extends JpaRepository<UserAccessScope, UUID> {

    List<UserAccessScope> findByUserId(UUID userId);

    List<UserAccessScope> findByUserIdAndDeletedAtIsNull(UUID userId);

    Optional<UserAccessScope> findByUserIdAndAccessScopeId(UUID userId, UUID accessScopeId);

    Optional<UserAccessScope> findByUserIdAndAccessScopeIdAndDeletedAtIsNull(UUID userId, UUID accessScopeId);

    boolean existsByUserIdAndAccessScopeId(UUID userId, UUID accessScopeId);

    boolean existsByUserIdAndAccessScopeIdAndDeletedAtIsNull(UUID userId, UUID accessScopeId);

    @Query("""
            select (count(assignment) > 0) from UserAccessScope assignment, AccessScope scope
            where assignment.accessScopeId = scope.id
              and assignment.userId = :userId
              and assignment.deletedAt is null
              and scope.deletedAt is null
              and scope.scopeType = :scopeType
            """)
    boolean hasActiveScopeType(
            @Param("userId") UUID userId,
            @Param("scopeType") ScopeType scopeType);
}
