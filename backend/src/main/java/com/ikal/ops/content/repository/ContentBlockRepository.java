package com.ikal.ops.content.repository;

import com.ikal.ops.content.domain.ContentBlock;
import com.ikal.ops.content.domain.ContentBlockStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContentBlockRepository extends JpaRepository<ContentBlock, UUID> {
    Optional<ContentBlock> findByIdAndDeletedAtIsNull(UUID id);

    Optional<ContentBlock> findByPageIdAndBlockKeyAndDeletedAtIsNull(UUID pageId, String blockKey);

    List<ContentBlock> findAllByPageIdAndStatusAndDeletedAtIsNullOrderBySortOrderAscBlockKeyAsc(
            UUID pageId, ContentBlockStatus status);

    boolean existsByPageIdAndBlockKeyAndDeletedAtIsNull(UUID pageId, String blockKey);

    List<ContentBlock> findAllByPageIdAndDeletedAtIsNullOrderBySortOrderAsc(UUID pageId);
}
