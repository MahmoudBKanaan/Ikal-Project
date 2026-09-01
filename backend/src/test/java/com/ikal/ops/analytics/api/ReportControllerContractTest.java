package com.ikal.ops.analytics.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

class ReportControllerContractTest {
    @Test
    void publishesDedicatedKbReportOperationsAndCanonicalPermissions() throws Exception {
        RequestMapping root = ReportController.class.getAnnotation(RequestMapping.class);
        assertThat(root.value()).containsExactly("/api/v1/reports");

        Method definitions = method("reportDefinitions");
        assertThat(definitions.getAnnotation(GetMapping.class).value()).containsExactly("/definitions");
        assertThat(definitions.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('analytics.read')");

        Method run = method("runReport");
        assertThat(run.getAnnotation(PostMapping.class).value()).containsExactly("/{code}/run");
        assertThat(run.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('analytics.read')");

        Method export = method("exportReport");
        assertThat(export.getAnnotation(PostMapping.class).value()).containsExactly("/{code}/exports");
        assertThat(export.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('analytics.read') and hasAuthority('analytics.export')");
    }

    private static Method method(String name) {
        return Arrays.stream(ReportController.class.getDeclaredMethods())
                .filter(method -> method.getName().equals(name)).findFirst().orElseThrow();
    }
}
