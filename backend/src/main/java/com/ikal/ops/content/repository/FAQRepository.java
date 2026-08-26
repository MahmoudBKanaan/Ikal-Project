package com.ikal.ops.content.repository;

import com.ikal.ops.content.domain.FAQ;
import com.ikal.ops.content.domain.FAQStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FAQRepository extends JpaRepository<FAQ, UUID> {
    Optional<FAQ> findByIdAndDeletedAtIsNull(UUID id);

    List<FAQ> findAllByStatusAndDeletedAtIsNullOrderBySortOrderAsc(FAQStatus status);

    List<FAQ> findAllByDeletedAtIsNullOrderBySortOrderAsc();
}
