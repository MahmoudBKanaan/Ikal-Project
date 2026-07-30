package com.ikal.ops.product.repository;

import com.ikal.ops.product.domain.ProductCategory;
import com.ikal.ops.product.domain.ProductCategoryStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductCategoryRepository extends JpaRepository<ProductCategory, UUID> {

    @Query("""
            select category
            from ProductCategory category
            where category.id = :id
              and category.deletedAt is null
            """)
    Optional<ProductCategory> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select category
            from ProductCategory category
            where category.ikalCompanyId = :ikalCompanyId
              and category.deletedAt is null
              and (:status is null or category.status = :status)
              and (cast(:query as string) is null
                   or lower(category.nameEn) like lower(concat('%', cast(:query as string), '%'))
                   or lower(category.nameAr) like lower(concat('%', cast(:query as string), '%')))
            order by category.nameEn asc
            """)
    List<ProductCategory> searchAccessible(
            @Param("ikalCompanyId") UUID ikalCompanyId,
            @Param("status") ProductCategoryStatus status,
            @Param("query") String query);
}
