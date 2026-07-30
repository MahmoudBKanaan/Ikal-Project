package com.ikal.ops.content.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.content.domain.ContentBlockStatus;
import java.lang.reflect.Method;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

@Tag("unit")
class ContentBlockRepositoryTest {

    @Test
    void exposesPageKeyAndOrderedStatusQueriesThatExcludeDeletedBlocks() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(ContentBlockRepository.class);
        Method byKey = ContentBlockRepository.class.getMethod(
                "findByPageIdAndBlockKeyAndDeletedAtIsNull", UUID.class, String.class);
        Method ordered = ContentBlockRepository.class.getMethod(
                "findAllByPageIdAndStatusAndDeletedAtIsNullOrderBySortOrderAscBlockKeyAsc",
                UUID.class, ContentBlockStatus.class);

        assertThat(byKey.getReturnType()).isEqualTo(java.util.Optional.class);
        assertThat(ordered.getReturnType()).isEqualTo(java.util.List.class);
    }
}
