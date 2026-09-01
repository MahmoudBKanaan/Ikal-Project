package com.ikal.ops.security.repository;

import com.ikal.ops.security.domain.Role;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoleRepository extends JpaRepository<Role, UUID> {

    Optional<Role> findByIkalCompanyIdAndCode(UUID ikalCompanyId, String code);

    @Query("""
            select role
            from Role role
            where role.id = :id
              and role.ikalCompanyId = :ikalCompanyId
              and role.deletedAt is null
            """)
    Optional<Role> findAccessibleById(
            @Param("id") UUID id,
            @Param("ikalCompanyId") UUID ikalCompanyId);

    @Query("""
            select role
            from Role role
            where role.ikalCompanyId = :ikalCompanyId
              and role.deletedAt is null
              and (cast(:query as string) is null
                   or lower(role.code) like lower(concat('%', cast(:query as string), '%'))
                   or lower(role.nameEn) like lower(concat('%', cast(:query as string), '%')))
            order by role.code asc
            """)
    List<Role> searchAccessible(
            @Param("ikalCompanyId") UUID ikalCompanyId,
            @Param("query") String query);

    @Query("""
            select count(role) > 0
            from Role role
            where role.id = :id
              and role.ikalCompanyId = :ikalCompanyId
              and role.deletedAt is null
            """)
    boolean existsByIdAndScope(
            @Param("id") UUID id,
            @Param("ikalCompanyId") UUID ikalCompanyId);

    @Query("""
            select role.code from UserRole assignment, Role role
            where assignment.roleId = role.id
              and assignment.userId = :userId
              and assignment.deletedAt is null
              and role.deletedAt is null
              and role.status = com.ikal.ops.security.domain.RoleStatus.ACTIVE
            """)
    List<String> findActiveCodesByUserId(@Param("userId") UUID userId);
}
