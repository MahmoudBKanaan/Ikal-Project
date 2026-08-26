package com.ikal.ops.content.repository;

import com.ikal.ops.content.domain.Banner;
import com.ikal.ops.content.domain.BannerStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BannerRepository extends JpaRepository<Banner, UUID> {
    Optional<Banner> findByIdAndDeletedAtIsNull(UUID id);

    List<Banner> findAllByBrandIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc(
            UUID brandId, BannerStatus status);

    List<Banner> findAllByBrandIdIsNullAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc(
            BannerStatus status);

    List<Banner> findAllByDeletedAtIsNullOrderByCreatedAtDesc();
}
