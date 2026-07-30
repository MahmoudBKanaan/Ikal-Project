package com.ikal.ops.content.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.content.domain.FAQStatus;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

@Tag("unit")
class FAQRepositoryTest {

    @Test
    void exposesOrderedActiveFaqQueryExcludingDeletedRows() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(FAQRepository.class);
        Method method = FAQRepository.class.getMethod(
                "findAllByStatusAndDeletedAtIsNullOrderBySortOrderAsc", FAQStatus.class);
        assertThat(method.getReturnType()).isEqualTo(java.util.List.class);
    }
}
