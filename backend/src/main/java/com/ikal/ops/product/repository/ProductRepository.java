package com.ikal.ops.product.repository;

import com.ikal.ops.product.domain.Product;
import com.ikal.ops.product.domain.ProductStatus;
import com.ikal.ops.product.domain.ProductType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, UUID> {

    @Query("""
            select product
            from Product product
            where product.id = :id
              and product.deletedAt is null
            """)
    Optional<Product> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select product
            from Product product
            where product.ikalCompanyId = :ikalCompanyId
              and product.deletedAt is null
              and (:productCategoryId is null or product.productCategoryId = :productCategoryId)
              and (:productType is null or product.productType = :productType)
              and (:status is null or product.status = :status)
              and (cast(:query as string) is null
                   or lower(product.nameEn) like lower(concat('%', cast(:query as string), '%'))
                   or lower(product.nameAr) like lower(concat('%', cast(:query as string), '%')))
            order by product.nameEn asc
            """)
    List<Product> searchAccessible(
            @Param("ikalCompanyId") UUID ikalCompanyId,
            @Param("productCategoryId") UUID productCategoryId,
            @Param("productType") ProductType productType,
            @Param("status") ProductStatus status,
            @Param("query") String query);
}
