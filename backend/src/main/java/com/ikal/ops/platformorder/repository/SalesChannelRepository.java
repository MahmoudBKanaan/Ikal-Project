package com.ikal.ops.platformorder.repository;

import com.ikal.ops.platformorder.domain.SalesChannel;
import com.ikal.ops.platformorder.domain.SalesChannelStatus;
import com.ikal.ops.platformorder.domain.SalesChannelType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SalesChannelRepository extends JpaRepository<SalesChannel, UUID> {
    Optional<SalesChannel> findByIdAndDeletedAtIsNull(UUID id);
    Optional<SalesChannel> findByCodeAndDeletedAtIsNull(String code);
    List<SalesChannel> findAllByStatusAndDeletedAtIsNullOrderByCodeAsc(SalesChannelStatus status);
    List<SalesChannel> findAllByTypeAndStatusAndDeletedAtIsNullOrderByCodeAsc(
            SalesChannelType type, SalesChannelStatus status);
}
