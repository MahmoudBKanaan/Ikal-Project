package com.ikal.ops.brand.repository;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandPositioning;
import com.ikal.ops.brand.domain.BrandStatus;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.common.search.ArabicSearchNormalizer;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BrandRepository extends JpaRepository<Brand, UUID> {

    Optional<Brand> findByBrandCode(String brandCode);

    @Query("""
            select brand from Brand brand
            where brand.status = com.ikal.ops.brand.domain.BrandStatus.ACTIVE
              and brand.deletedAt is null
            order by brand.brandCode asc
            """)
    List<Brand> findPublicActiveBrands();

    @Query("""
            select brand from Brand brand
            where lower(brand.brandCode) = lower(:brandCode)
              and brand.status = com.ikal.ops.brand.domain.BrandStatus.ACTIVE
              and brand.deletedAt is null
            """)
    Optional<Brand> findPublicActiveByBrandCode(@Param("brandCode") String brandCode);

    @Query("""
            select brand
            from Brand brand
            where brand.id = :id
              and brand.deletedAt is null
            """)
    Optional<Brand> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select brand
            from Brand brand
            where brand.ikalCompanyId = :ikalCompanyId
              and brand.deletedAt is null
              and (:legalEntityId is null or brand.legalEntityId = :legalEntityId)
              and (:brandType is null or brand.brandType = :brandType)
              and (:positioning is null or brand.positioning = :positioning)
              and (:status is null or brand.status = :status)
              and (cast(:normalizedQuery as string) is null
                   or lower(brand.brandCode) like concat('%', cast(:normalizedQuery as string), '%')
                   or brand.normalizedSearchText like concat('%', cast(:normalizedQuery as string), '%'))
            order by brand.brandCode asc
            """)
    List<Brand> searchAccessibleNormalized(
            @Param("ikalCompanyId") UUID ikalCompanyId,
            @Param("legalEntityId") UUID legalEntityId,
            @Param("brandType") BrandType brandType,
            @Param("positioning") BrandPositioning positioning,
            @Param("status") BrandStatus status,
            @Param("normalizedQuery") String normalizedQuery);

    default List<Brand> searchAccessible(
            UUID ikalCompanyId,
            UUID legalEntityId,
            BrandType brandType,
            BrandPositioning positioning,
            BrandStatus status,
            String query) {
        String normalizedQuery = query == null
                ? null
                : ArabicSearchNormalizer.normalizeForSearch(query);
        return searchAccessibleNormalized(ikalCompanyId, legalEntityId, brandType,
                positioning, status, normalizedQuery);
    }

    /**
     * Lists all accessible brands owned by a legal entity (multi-brand ownership, SKB §1.3 / §18.3).
     *
     * <p><strong>Ensure one legal entity can own multiple brands.</strong> Returns a list, never a
     * single-row assumption.
     */
    @Query("""
            select brand
            from Brand brand
            where brand.legalEntityId = :legalEntityId
              and brand.deletedAt is null
            order by brand.brandCode asc
            """)
    List<Brand> findAccessibleByLegalEntityId(@Param("legalEntityId") UUID legalEntityId);
}
