package com.ikal.ops.product.repository;

import com.ikal.ops.product.domain.ProductVariant;
import com.ikal.ops.product.domain.ProductVariantStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, UUID> {

    @Query("""
            select variant from ProductVariant variant
            where variant.id = :id and variant.deletedAt is null
            """)
    Optional<ProductVariant> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select variant from ProductVariant variant
            where variant.sku = :sku and variant.deletedAt is null
            """)
    Optional<ProductVariant> findAccessibleBySku(@Param("sku") String sku);

    @Query("""
            select count(variant) > 0
            from ProductVariant variant
            where variant.sku = :sku
              and variant.deletedAt is null
              and (:excludeId is null or variant.id <> :excludeId)
            """)
    boolean existsAccessibleSku(@Param("sku") String sku, @Param("excludeId") UUID excludeId);

    @Query("""
            select variant
            from ProductVariant variant
            where variant.productId = :productId
              and variant.deletedAt is null
              and (:status is null or variant.status = :status)
              and (cast(:query as string) is null
                   or lower(variant.nameEn) like lower(concat('%', cast(:query as string), '%'))
                   or lower(variant.nameAr) like lower(concat('%', cast(:query as string), '%'))
                   or lower(variant.sku) like lower(concat('%', cast(:query as string), '%')))
            order by variant.nameEn asc
            """)
    List<ProductVariant> searchAccessible(
            @Param("productId") UUID productId,
            @Param("status") ProductVariantStatus status,
            @Param("query") String query);
}
