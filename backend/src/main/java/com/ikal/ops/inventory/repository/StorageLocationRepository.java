package com.ikal.ops.inventory.repository;

import com.ikal.ops.inventory.domain.StorageLocation;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StorageLocationRepository extends JpaRepository<StorageLocation, UUID> {
    Optional<StorageLocation> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id, UUID companyId);
    List<StorageLocation> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByNameEn(UUID companyId);
    boolean existsByIkalCompanyIdAndCodeAndDeletedAtIsNull(UUID companyId, String code);
}
