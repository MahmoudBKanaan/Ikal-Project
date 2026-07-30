package com.ikal.ops.menu.repository;

import com.ikal.ops.common.search.ArabicSearchNormalizer;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.domain.MenuItemStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MenuItemRepository extends JpaRepository<MenuItem, UUID> {

    @Query("select item from MenuItem item where item.id = :id and item.deletedAt is null")
    Optional<MenuItem> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select item
            from MenuItem item
            where item.ikalCompanyId = :ikalCompanyId
              and item.brandId = :brandId
              and item.menuId = :menuId
              and item.deletedAt is null
              and (:menuCategoryId is null or item.menuCategoryId = :menuCategoryId)
              and (:status is null or item.status = :status)
              and (cast(:normalizedQuery as string) is null
                   or item.normalizedSearchText like concat('%', cast(:normalizedQuery as string), '%'))
            order by item.displayNameEn asc
            """)
    List<MenuItem> searchAccessibleNormalized(
            @Param("ikalCompanyId") UUID ikalCompanyId,
            @Param("brandId") UUID brandId,
            @Param("menuId") UUID menuId,
            @Param("menuCategoryId") UUID menuCategoryId,
            @Param("status") MenuItemStatus status,
            @Param("normalizedQuery") String normalizedQuery);

    default List<MenuItem> searchAccessible(
            UUID ikalCompanyId,
            UUID brandId,
            UUID menuId,
            UUID menuCategoryId,
            MenuItemStatus status,
            String query) {
        String normalizedQuery = query == null
                ? null
                : ArabicSearchNormalizer.normalizeForSearch(query);
        return searchAccessibleNormalized(
                ikalCompanyId, brandId, menuId, menuCategoryId, status, normalizedQuery);
    }
}
