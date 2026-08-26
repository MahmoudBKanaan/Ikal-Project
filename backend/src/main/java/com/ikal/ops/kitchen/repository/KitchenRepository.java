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

    @Query("""
            select kitchen from Kitchen kitchen
            where kitchen.ikalCompanyId = :ikalCompanyId
              and kitchen.outletId = :outletId
              and kitchen.routingKey = :routingKey
              and kitchen.status = com.ikal.ops.kitchen.domain.KitchenStatus.ACTIVE
              and kitchen.deletedAt is null
            """)
    Optional<Kitchen> findActiveByOutletAndRoutingKey(
            @Param("ikalCompanyId") UUID ikalCompanyId,
            @Param("outletId") UUID outletId,
            @Param("routingKey") String routingKey);

    List<Kitchen> findAllByIkalCompanyIdAndOutletIdAndStatusAndDeletedAtIsNullOrderByNameEnAsc(
            UUID ikalCompanyId, UUID outletId, KitchenStatus status);

    /** Compatibility name; candidates are derived strictly through outlet -> brand ownership. */
    @Query("""
            select kitchen from Kitchen kitchen join Outlet outlet on outlet.id = kitchen.outletId
            where kitchen.ikalCompanyId = :ikalCompanyId and outlet.ikalCompanyId = :ikalCompanyId
              and outlet.brandId = :brandId and (:outletId is null or outlet.id = :outletId)
              and kitchen.status = com.ikal.ops.kitchen.domain.KitchenStatus.ACTIVE
              and kitchen.deletedAt is null and outlet.deletedAt is null
            order by kitchen.nameEn, kitchen.id
            """)
    List<Kitchen> findActiveBrandRoutingCandidates(UUID ikalCompanyId, UUID brandId, UUID outletId);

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

}
