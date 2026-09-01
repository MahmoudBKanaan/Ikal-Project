package com.ikal.ops.security.repository;

import com.ikal.ops.security.ScopeType;
import com.ikal.ops.security.domain.AccessScope;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccessScopeRepository extends JpaRepository<AccessScope, UUID> {

    Optional<AccessScope> findByIkalCompanyIdAndScopeTypeAndScopeId(
            UUID ikalCompanyId,
            ScopeType scopeType,
            UUID scopeId);

    @Query("""
            select scope
            from AccessScope scope
            where scope.id = :id
              and scope.ikalCompanyId = :ikalCompanyId
              and scope.deletedAt is null
            """)
    Optional<AccessScope> findAccessibleById(
            @Param("id") UUID id,
            @Param("ikalCompanyId") UUID ikalCompanyId);

    @Query("""
            select scope
            from AccessScope scope
            where scope.ikalCompanyId = :ikalCompanyId
              and scope.deletedAt is null
              and (:query is null
                   or lower(scope.nameEn) like lower(concat('%', :query, '%'))
                   or lower(scope.nameAr) like lower(concat('%', :query, '%')))
            order by scope.nameEn asc
            """)
    List<AccessScope> searchAccessible(
            @Param("ikalCompanyId") UUID ikalCompanyId,
            @Param("query") String query);

    @Query("""
            select count(scope) > 0
            from AccessScope scope
            where scope.id = :id
              and scope.ikalCompanyId = :ikalCompanyId
              and scope.deletedAt is null
            """)
    boolean existsByIdAndScope(
            @Param("id") UUID id,
            @Param("ikalCompanyId") UUID ikalCompanyId);

    List<AccessScope> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByNameEnAsc(
            UUID ikalCompanyId);
}
