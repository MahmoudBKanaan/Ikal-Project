package com.ikal.ops.menu.repository;

import com.ikal.ops.menu.domain.MenuCategory;
import com.ikal.ops.menu.domain.MenuCategoryStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MenuCategoryRepository extends JpaRepository<MenuCategory, UUID> {

    @Query("""
            select category from MenuCategory category
            where category.id = :id and category.deletedAt is null
            """)
    Optional<MenuCategory> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select category
            from MenuCategory category
            where category.menuId = :menuId
              and category.deletedAt is null
              and (:parentCategoryId is null or category.parentCategoryId = :parentCategoryId)
              and (:status is null or category.status = :status)
              and (cast(:query as string) is null
                   or lower(category.nameEn) like lower(concat('%', cast(:query as string), '%'))
                   or lower(category.nameAr) like lower(concat('%', cast(:query as string), '%')))
            order by category.sortOrder asc, category.nameEn asc
            """)
    List<MenuCategory> searchAccessible(
            @Param("menuId") UUID menuId,
            @Param("parentCategoryId") UUID parentCategoryId,
            @Param("status") MenuCategoryStatus status,
            @Param("query") String query);
}
