package com.ikal.ops.security.repository;

import com.ikal.ops.security.domain.UserRole;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRoleRepository extends JpaRepository<UserRole, UUID> {

    List<UserRole> findByUserId(UUID userId);

    Optional<UserRole> findByUserIdAndRoleId(UUID userId, UUID roleId);

    Optional<UserRole> findByUserIdAndRoleIdAndDeletedAtIsNull(UUID userId, UUID roleId);

    boolean existsByUserIdAndRoleId(UUID userId, UUID roleId);

    boolean existsByUserIdAndRoleIdAndDeletedAtIsNull(UUID userId, UUID roleId);

    @Query("""
            select (count(ur) > 0) from UserRole ur, Role r
            where ur.roleId = r.id and ur.userId = :userId
              and r.ikalCompanyId = :companyId
              and lower(r.code) in ('dev_super_admin', 'dev.full.access')
              and r.status = com.ikal.ops.security.domain.RoleStatus.ACTIVE
              and ur.deletedAt is null and r.deletedAt is null
            """)
    boolean hasActiveDevSuperAdminRole(@Param("userId") UUID userId,
            @Param("companyId") UUID companyId);
}
