package com.ikal.ops.content.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.content.domain.LegalDocumentStatus;
import com.ikal.ops.content.domain.LegalDocumentType;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

@Tag("unit")
class LegalDocumentRepositoryTest {

    @Test
    void exposesVersionAndLatestPublishedQueriesExcludingDeletedRows() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(LegalDocumentRepository.class);
        Method byVersion = LegalDocumentRepository.class.getMethod(
                "findByTypeAndDocumentVersionAndDeletedAtIsNull",
                LegalDocumentType.class, String.class);
        Method latest = LegalDocumentRepository.class.getMethod(
                "findFirstByTypeAndStatusAndDeletedAtIsNullOrderByPublishedAtDesc",
                LegalDocumentType.class, LegalDocumentStatus.class);

        assertThat(byVersion.getReturnType()).isEqualTo(java.util.Optional.class);
        assertThat(latest.getReturnType()).isEqualTo(java.util.Optional.class);
    }
}
