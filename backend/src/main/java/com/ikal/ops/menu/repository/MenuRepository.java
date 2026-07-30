package com.ikal.ops.menu.repository;

import com.ikal.ops.menu.domain.Menu;
import com.ikal.ops.menu.domain.MenuStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MenuRepository extends JpaRepository<Menu, UUID> {

    @Query("""
            select menu from Menu menu
            where menu.id = :id and menu.deletedAt is null
            """)
    Optional<Menu> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select menu
            from Menu menu
            where menu.brandId = :brandId
              and menu.deletedAt is null
              and (:status is null or menu.status = :status)
              and (cast(:query as string) is null
                   or lower(menu.nameEn) like lower(concat('%', cast(:query as string), '%'))
                   or lower(menu.nameAr) like lower(concat('%', cast(:query as string), '%')))
            order by menu.nameEn asc
            """)
    List<Menu> searchAccessible(
            @Param("brandId") UUID brandId,
            @Param("status") MenuStatus status,
            @Param("query") String query);
}
