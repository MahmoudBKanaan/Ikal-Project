package com.ikal.ops.file.repository;

import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.domain.FileStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FileAssetRepository extends JpaRepository<FileAsset, UUID> {

    @Query("select file from FileAsset file where file.id = :id and file.deletedAt is null")
    Optional<FileAsset> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select file from FileAsset file
            where file.id = :id
              and file.ikalCompanyId = :ikalCompanyId
              and file.deletedAt is null
            """)
    Optional<FileAsset> findAccessibleByIdAndIkalCompanyId(
            @Param("id") UUID id,
            @Param("ikalCompanyId") UUID ikalCompanyId);

    Optional<FileAsset> findByStorageKey(String storageKey);

    @Query("""
            select file from FileAsset file
            where file.ikalCompanyId = :ikalCompanyId
              and file.deletedAt is null
              and file.id in :ids
            """)
    List<FileAsset> findAccessibleByIdsAndIkalCompanyId(
            @Param("ids") java.util.Collection<UUID> ids,
            @Param("ikalCompanyId") UUID ikalCompanyId);

    @Query("""
            select file from FileAsset file
            where file.ikalCompanyId = :ikalCompanyId
              and file.deletedAt is null
              and (:purpose is null or file.purpose = :purpose)
              and (:status is null or file.status = :status)
            order by file.uploadedAt desc
            """)
    List<FileAsset> searchAccessible(
            @Param("ikalCompanyId") UUID ikalCompanyId,
            @Param("purpose") FilePurpose purpose,
            @Param("status") FileStatus status);
}
