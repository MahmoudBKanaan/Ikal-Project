package com.ikal.ops.content.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.content.domain.PageStatus;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

@Tag("unit")
class PageRepositoryTest {

    @Test
    void exposesActiveSlugAndPublishedPageQueries() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(PageRepository.class);

        Method bySlug = PageRepository.class.getMethod(
                "findBySlugAndDeletedAtIsNull", String.class);
        Method publishedBySlug = PageRepository.class.getMethod(
                "findBySlugAndStatusAndDeletedAtIsNull", String.class, PageStatus.class);
        Method byStatus = PageRepository.class.getMethod(
                "findAllByStatusAndDeletedAtIsNullOrderBySlugAsc", PageStatus.class);
        Method managementList = PageRepository.class.getMethod(
                "findAllByDeletedAtIsNullOrderBySlugAsc");

        assertThat(bySlug.getReturnType()).isEqualTo(java.util.Optional.class);
        assertThat(publishedBySlug.getReturnType()).isEqualTo(java.util.Optional.class);
        assertThat(byStatus.getReturnType()).isEqualTo(java.util.List.class);
        assertThat(managementList.getReturnType()).isEqualTo(java.util.List.class);
    }
}
