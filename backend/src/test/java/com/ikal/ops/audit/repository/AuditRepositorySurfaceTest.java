package com.ikal.ops.audit.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;
import org.springframework.data.repository.CrudRepository;

class AuditRepositorySurfaceTest {

    @Test
    void auditRepositoriesDoNotExposeInheritedDeletionMethods() {
        assertAppendOnlySurface(AuditEventRepository.class);
        assertAppendOnlySurface(SecurityEventRepository.class);
    }

    private static void assertAppendOnlySurface(Class<?> repositoryType) {
        assertThat(CrudRepository.class.isAssignableFrom(repositoryType)).isFalse();
        assertThat(repositoryType.getMethods())
                .extracting(Method::getName)
                .noneMatch(methodName -> methodName.startsWith("delete"));
    }
}
