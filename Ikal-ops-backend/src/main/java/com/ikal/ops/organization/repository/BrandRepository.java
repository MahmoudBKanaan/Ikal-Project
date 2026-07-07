package com.ikal.ops.organization.repository;

import com.ikal.ops.organization.domain.Brand;
import com.ikal.ops.organization.domain.BrandPositioning;
import com.ikal.ops.organization.domain.BrandStatus;
import com.ikal.ops.organization.domain.BrandType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BrandRepository extends JpaRepository<Brand, UUID> {

    Optional<Brand> findByBrandCode(String brandCode);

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
              and (:brandType is null or brand.brandType = :brandType)
              and (:positioning is null or brand.positioning = :positioning)
              and (:status is null or brand.status = :status)
              and (cast(:query as string) is null
                   or lower(brand.brandCode) like lower(concat('%', cast(:query as string), '%'))
                   or lower(brand.nameEn) like lower(concat('%', cast(:query as string), '%'))
                   or lower(brand.nameAr) like lower(concat('%', cast(:query as string), '%')))
            order by brand.brandCode asc
            """)
    List<Brand> searchAccessible(
            @Param("ikalCompanyId") UUID ikalCompanyId,
            @Param("brandType") BrandType brandType,
            @Param("positioning") BrandPositioning positioning,
            @Param("status") BrandStatus status,
            @Param("query") String query);
}
