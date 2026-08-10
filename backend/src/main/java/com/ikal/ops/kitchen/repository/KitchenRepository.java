package com.ikal.ops.kitchen.repository;

import com.ikal.ops.kitchen.domain.Kitchen;
import com.ikal.ops.kitchen.domain.KitchenStatus;
import com.ikal.ops.kitchen.domain.KitchenType;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface KitchenRepository extends JpaRepository<Kitchen, UUID>, JpaSpecificationExecutor<Kitchen> {

    @Query("""
            select kitchen
            from Kitchen kitchen
            where kitchen.id = :id
              and kitchen.deletedAt is null
            """)
    Optional<Kitchen> findAccessibleById(@Param("id") UUID id);

    default List<Kitchen> searchAccessible(
            UUID ikalCompanyId, UUID outletId, String kitchenType, String status, String query) {
        return findAll((root, criteriaQuery, builder) -> {
            var predicate = builder.and(
                    builder.equal(root.get("ikalCompanyId"), ikalCompanyId),
                    builder.isNull(root.get("deletedAt")));
            if (outletId != null) {
                predicate = builder.and(predicate, builder.equal(root.get("outletId"), outletId));
            }
            if (kitchenType != null) {
                predicate = builder.and(
                        predicate, builder.equal(root.get("kitchenType"), KitchenType.valueOf(kitchenType)));
            }
            if (status != null) {
                predicate = builder.and(predicate, builder.equal(root.get("status"), KitchenStatus.valueOf(status)));
            }
            if (query != null) {
                String pattern = "%" + query.toLowerCase(Locale.ROOT) + "%";
                predicate = builder.and(
                        predicate,
                        builder.or(
                                builder.like(builder.lower(root.get("nameEn")), pattern),
                                builder.like(builder.lower(root.get("nameAr")), pattern)));
            }
            return predicate;
        }, Sort.by(Sort.Direction.ASC, "nameEn"));
    }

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
