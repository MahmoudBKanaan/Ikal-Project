package com.ikal.ops.content.repository;

import com.ikal.ops.content.domain.HeroImage;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HeroImageRepository extends JpaRepository<HeroImage, UUID> {
    List<HeroImage> findAllByBrandIdAndDeletedAtIsNullOrderBySortOrderAsc(UUID brandId);

    Optional<HeroImage> findByIdAndDeletedAtIsNull(UUID id);

    long countByBrandIdAndDeletedAtIsNull(UUID brandId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select image from HeroImage image where image.brandId = :brandId and image.deletedAt is null order by image.sortOrder")
    List<HeroImage> lockActiveByBrandId(@Param("brandId") UUID brandId);
}
