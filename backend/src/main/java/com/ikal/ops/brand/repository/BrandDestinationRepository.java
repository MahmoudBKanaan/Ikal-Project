package com.ikal.ops.brand.repository;

import com.ikal.ops.brand.domain.BrandDestination;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BrandDestinationRepository extends JpaRepository<BrandDestination, UUID> {

    @Query("""
            select destination
            from BrandDestination destination
            where destination.id = :id
              and destination.deletedAt is null
            """)
    Optional<BrandDestination> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select destination
            from BrandDestination destination
            where destination.brandId = :brandId
              and destination.deletedAt is null
            order by destination.sortOrder asc, destination.labelEn asc
            """)
    List<BrandDestination> findAccessibleByBrandId(@Param("brandId") UUID brandId);
}
