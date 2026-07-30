package com.ikal.ops.kitchen.repository;

import com.ikal.ops.kitchen.domain.BrandKitchen;
import com.ikal.ops.kitchen.domain.BrandKitchenStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BrandKitchenRepository extends JpaRepository<BrandKitchen, UUID> {

    @Query("""
            select brandKitchen
            from BrandKitchen brandKitchen
            where brandKitchen.id = :id
              and brandKitchen.deletedAt is null
            """)
    Optional<BrandKitchen> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select brandKitchen
            from BrandKitchen brandKitchen
            where brandKitchen.brandId = :brandId
              and brandKitchen.kitchenId = :kitchenId
              and brandKitchen.deletedAt is null
            """)
    Optional<BrandKitchen> findAccessibleByBrandIdAndKitchenId(
            @Param("brandId") UUID brandId,
            @Param("kitchenId") UUID kitchenId);

    @Query("""
            select brandKitchen
            from BrandKitchen brandKitchen
            where brandKitchen.deletedAt is null
              and (:brandId is null or brandKitchen.brandId = :brandId)
              and (:kitchenId is null or brandKitchen.kitchenId = :kitchenId)
              and (:status is null or brandKitchen.status = :status)
            order by brandKitchen.brandId asc, brandKitchen.kitchenId asc
            """)
    List<BrandKitchen> searchAccessible(
            @Param("brandId") UUID brandId,
            @Param("kitchenId") UUID kitchenId,
            @Param("status") BrandKitchenStatus status);
}
