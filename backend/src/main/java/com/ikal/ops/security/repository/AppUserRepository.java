package com.ikal.ops.security.repository;

import com.ikal.ops.security.domain.AppUser;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppUserRepository extends JpaRepository<AppUser, UUID> {

    boolean existsByEmailIgnoreCaseAndDeletedAtIsNull(String email);

    @Query("""
            select appUser
            from AppUser appUser
            where appUser.id = :id
              and appUser.ikalCompanyId = :ikalCompanyId
              and appUser.deletedAt is null
            """)
    Optional<AppUser> findAccessibleById(
            @Param("id") UUID id,
            @Param("ikalCompanyId") UUID ikalCompanyId);

    @Query("""
            select appUser
            from AppUser appUser
            where appUser.ikalCompanyId = :ikalCompanyId
              and appUser.deletedAt is null
              and (cast(:query as string) is null
                   or lower(appUser.email) like lower(concat('%', cast(:query as string), '%'))
                   or lower(appUser.displayName) like lower(concat('%', cast(:query as string), '%')))
            order by appUser.displayName asc
            """)
    List<AppUser> searchAccessible(
            @Param("ikalCompanyId") UUID ikalCompanyId,
            @Param("query") String query);

    @Query("""
            select count(appUser) > 0
            from AppUser appUser
            where appUser.id = :id
              and appUser.ikalCompanyId = :ikalCompanyId
              and appUser.deletedAt is null
            """)
    boolean existsByIdAndScope(
            @Param("id") UUID id,
            @Param("ikalCompanyId") UUID ikalCompanyId);
}
