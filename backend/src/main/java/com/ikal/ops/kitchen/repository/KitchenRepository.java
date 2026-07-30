package com.ikal.ops.kitchen.repository;

import com.ikal.ops.kitchen.domain.Kitchen;
import com.ikal.ops.kitchen.domain.KitchenStatus;
import com.ikal.ops.kitchen.domain.KitchenType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface KitchenRepository extends JpaRepository<Kitchen, UUID> {

    @Query("""
            select kitchen
            from Kitchen kitchen
            where kitchen.id = :id
              and kitchen.deletedAt is null
            """)
    Optional<Kitchen> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select kitchen
            from Kitchen kitchen
            where kitchen.ikalCompanyId = :ikalCompanyId
              and kitchen.deletedAt is null
              and (:outletId is null or kitchen.outletId = :outletId)
              and (:kitchenType is null or kitchen.kitchenType = :kitchenType)
              and (:status is null or kitchen.status = :status)
              and (cast(:query as string) is null
                   or lower(kitchen.nameEn) like lower(concat('%', cast(:query as string), '%'))
                   or lower(kitchen.nameAr) like lower(concat('%', cast(:query as string), '%')))
            order by kitchen.nameEn asc
            """)
    List<Kitchen> searchAccessible(
            @Param("ikalCompanyId") UUID ikalCompanyId,
            @Param("outletId") UUID outletId,
            @Param("kitchenType") KitchenType kitchenType,
            @Param("status") KitchenStatus status,
            @Param("query") String query);

    @Query("""
            select kitchen
            from BrandKitchen brandKitchen
            join Brand brand on brand.id = brandKitchen.brandId
            join Kitchen kitchen on kitchen.id = brandKitchen.kitchenId
            where brandKitchen.brandId = :brandId
              and brandKitchen.status = com.ikal.ops.kitchen.domain.BrandKitchenStatus.ACTIVE
              and brandKitchen.deletedAt is null
              and brand.ikalCompanyId = :ikalCompanyId
              and brand.deletedAt is null
              and kitchen.ikalCompanyId = :ikalCompanyId
              and kitchen.status = com.ikal.ops.kitchen.domain.KitchenStatus.ACTIVE
              and kitchen.deletedAt is null
              and (:outletId is null or kitchen.outletId = :outletId)
            order by kitchen.nameEn asc, kitchen.id asc
            """)
    List<Kitchen> findActiveBrandRoutingCandidates(
            @Param("ikalCompanyId") UUID ikalCompanyId,
            @Param("brandId") UUID brandId,
            @Param("outletId") UUID outletId);
}
