package com.ikal.ops.platformorder.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.platformorder.domain.SalesChannel;
import com.ikal.ops.platformorder.domain.SalesChannelStatus;
import com.ikal.ops.platformorder.domain.SalesChannelType;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

class SalesChannelRepositoryTest {
    @Test
    void exposesOnlySoftDeleteAwareCatalogQueries() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(SalesChannelRepository.class);
        assertThat(SalesChannelRepository.class.getMethod(
                "findByIdAndDeletedAtIsNull",UUID.class).getReturnType())
                .isEqualTo(java.util.Optional.class);
        assertThat(SalesChannelRepository.class.getMethod(
                "findByCodeAndDeletedAtIsNull",String.class).getReturnType())
                .isEqualTo(java.util.Optional.class);
        assertThat(SalesChannelRepository.class.getMethod(
                "findAllByStatusAndDeletedAtIsNullOrderByCodeAsc",SalesChannelStatus.class)
                .getReturnType()).isEqualTo(java.util.List.class);
        assertThat(SalesChannelRepository.class.getMethod(
                "findAllByTypeAndStatusAndDeletedAtIsNullOrderByCodeAsc",
                SalesChannelType.class,SalesChannelStatus.class).getReturnType())
                .isEqualTo(java.util.List.class);
    }
}
