package com.ikal.ops.brand.repository;

import com.ikal.ops.brand.domain.BrandContactProfile;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BrandContactProfileRepository extends JpaRepository<BrandContactProfile, UUID> {

    @Query("""
            select profile
            from BrandContactProfile profile
            where profile.brandId = :brandId
              and profile.deletedAt is null
            """)
    Optional<BrandContactProfile> findActiveByBrandId(@Param("brandId") UUID brandId);
}
