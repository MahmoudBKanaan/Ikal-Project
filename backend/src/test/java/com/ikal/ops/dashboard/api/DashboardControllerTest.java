package com.ikal.ops.dashboard.api;
import static org.assertj.core.api.Assertions.assertThat;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.dashboard.dto.DashboardResponse;
import com.ikal.ops.dashboard.dto.DashboardScope;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import java.lang.reflect.Method;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

class DashboardControllerTest {
    @Test
    void exposesCanonicalGeneratedManagementOperation() throws Exception {
        RequestMapping root = DashboardController.class.getAnnotation(RequestMapping.class);
        Method method = DashboardController.class.getDeclaredMethod("get", CurrentUser.class,
                UUID.class, UUID.class, UUID.class, UUID.class);

        assertThat(root.value()).containsExactly("/api/v1/dashboard");
        assertThat(method.getAnnotation(GetMapping.class)).isNotNull();
        assertThat(method.getAnnotation(Operation.class).operationId())
                .isEqualTo("getManagementDashboard");
    }

    @Test
    void unauthorizedSectionsAreAbsentFromTheWireContract() throws Exception {
        DashboardResponse response = new DashboardResponse(Instant.EPOCH,
                new DashboardScope(UUID.randomUUID(), null, null, null, null),
                null, null, null, null, null, null, null, List.of());

        String json = new ObjectMapper().findAndRegisterModules().writeValueAsString(response);

        assertThat(json).doesNotContain("orderStages", "unresolvedComplaints", "openApplications",
                "pendingHrRequests", "inventoryItems", "finance", "unresolvedSecurityAlerts");
    }
}
