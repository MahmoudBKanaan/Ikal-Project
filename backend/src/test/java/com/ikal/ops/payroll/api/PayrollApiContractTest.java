package com.ikal.ops.payroll.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag("architecture")
class PayrollApiContractTest {
    private record Route(String method, Class<? extends Annotation> mapping,
            String path, String permission, boolean idempotent) {}

    @Test
    void exposesTheKbPayrollSurfaceWithDedicatedOperationIds() {
        assertThat(PayrollController.class.getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/v1/payroll");
        List<Route> routes = List.of(
                new Route("searchSalaryProfiles", GetMapping.class, "/salary-profiles", "payroll.manage", false),
                new Route("createSalaryProfile", PostMapping.class, "/salary-profiles", "payroll.manage", true),
                new Route("updateSalaryProfile", PatchMapping.class, "/salary-profiles/{id}", "payroll.manage", true),
                new Route("searchPayrollRuns", GetMapping.class, "/runs", "payroll.manage", false),
                new Route("createPayrollRun", PostMapping.class, "/runs", "payroll.manage", true),
                new Route("getPayrollRun", GetMapping.class, "/runs/{id}", "payroll.manage", false),
                new Route("calculatePayrollRun", PostMapping.class, "/runs/{id}/calculate", "payroll.manage", true),
                new Route("submitPayrollRun", PostMapping.class, "/runs/{id}/submit", "payroll.manage", true),
                new Route("approvePayrollRun", PostMapping.class, "/runs/{id}/approve", "payroll.approve", true),
                new Route("postPayrollRun", PostMapping.class, "/runs/{id}/post", "payroll.approve", true),
                new Route("searchAdvancePaymentRequests", GetMapping.class, "/advances", "payroll.manage", false),
                new Route("createAdvancePaymentRequest", PostMapping.class, "/advances", "payroll.manage", true),
                new Route("approveAdvancePaymentRequest", PostMapping.class, "/advances/{id}/approve", "payroll.approve", true),
                new Route("searchEndOfServiceCalculations", GetMapping.class, "/eos", "payroll.manage", false),
                new Route("previewEndOfService", GetMapping.class, "/eos/{employeeId}/preview", "payroll.manage", false),
                new Route("calculateEndOfService", PostMapping.class, "/eos/{employeeId}/calculate", "payroll.manage", true));
        routes.forEach(PayrollApiContractTest::assertRoute);
    }

    private static void assertRoute(Route route) {
        Method method = Arrays.stream(PayrollController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals(route.method())).findFirst().orElseThrow();
        assertThat(mappingPath(method, route.mapping())).containsExactly(route.path());
        String guard = method.getAnnotation(PreAuthorize.class).value();
        assertThat(guard).contains(route.permission());
        if (route.idempotent()) {
            assertThat(Arrays.stream(method.getParameterAnnotations()).flatMap(Arrays::stream)
                    .filter(RequestHeader.class::isInstance).map(RequestHeader.class::cast)
                    .anyMatch(header -> header.value().equals("Idempotency-Key"))).isTrue();
        }
    }

    private static String[] mappingPath(Method method, Class<? extends Annotation> type) {
        Annotation mapping = method.getAnnotation(type);
        if (mapping instanceof GetMapping value) return value.value();
        if (mapping instanceof PostMapping value) return value.value();
        if (mapping instanceof PatchMapping value) return value.value();
        throw new AssertionError("unsupported mapping");
    }
}
