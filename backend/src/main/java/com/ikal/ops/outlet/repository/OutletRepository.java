package com.ikal.ops.outlet.repository;

import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.outlet.domain.OutletType;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OutletRepository extends JpaRepository<Outlet, UUID>, JpaSpecificationExecutor<Outlet> {

    List<Outlet> findAllByBrandIdAndStatusAndDeletedAtIsNullOrderByNameEnAsc(
            UUID brandId, OutletStatus status);

    boolean existsByBrandIdAndDefaultOutletTrueAndDeletedAtIsNull(UUID brandId);

    @Query("""
            select outlet
            from Outlet outlet
            where outlet.legalEntityId = :legalEntityId
              and outlet.deletedAt is null
            order by outlet.nameEn asc
            """)
    List<Outlet> findAccessibleByLegalEntityId(@Param("legalEntityId") UUID legalEntityId);

    @Query("""
            select outlet
            from Outlet outlet
            where outlet.id = :id
              and outlet.deletedAt is null
            """)
    Optional<Outlet> findAccessibleById(@Param("id") UUID id);

    default List<Outlet> searchAccessible(
            UUID ikalCompanyId,
            UUID brandId,
            UUID legalEntityId,
            String outletType,
            String status,
            String city,
            String query) {
        return findAll((root, criteriaQuery, builder) -> {
            var predicate = builder.and(
                    builder.equal(root.get("ikalCompanyId"), ikalCompanyId),
                    builder.isNull(root.get("deletedAt")));
            if (brandId != null) {
                predicate = builder.and(predicate, builder.equal(root.get("brandId"), brandId));
            }
            if (legalEntityId != null) {
                predicate = builder.and(predicate, builder.equal(root.get("legalEntityId"), legalEntityId));
            }
            if (outletType != null) {
                predicate = builder.and(
                        predicate, builder.equal(root.get("outletType"), OutletType.valueOf(outletType)));
            }
            if (status != null) {
                predicate = builder.and(predicate, builder.equal(root.get("status"), OutletStatus.valueOf(status)));
            }
            if (city != null) {
                predicate = builder.and(
                        predicate, builder.equal(builder.lower(root.get("city")), city.toLowerCase(Locale.ROOT)));
            }
            if (query != null) {
                String pattern = "%" + query.toLowerCase(Locale.ROOT) + "%";
                predicate = builder.and(
                        predicate,
                        builder.or(
                                builder.like(builder.lower(root.get("nameEn")), pattern),
                                builder.like(builder.lower(root.get("nameAr")), pattern),
                                builder.like(builder.lower(root.get("city")), pattern)));
            }
            return predicate;
        }, Sort.by(Sort.Direction.ASC, "nameEn"));
    }
}
