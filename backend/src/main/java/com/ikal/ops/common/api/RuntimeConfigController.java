package com.ikal.ops.common.api;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public, non-secret browser bootstrap configuration. */
@RestController
@RequestMapping("/api/v1/runtime-config")
public class RuntimeConfigController {
    private static final String DEFAULT_AVAILABLE_MODULES =
            "dashboardAggregate,brandSelector,legalEntitySelector,branchSelector,menuList,itemEditor,priceEditor,"
                    + "modifierEditor,offersEditor,loyalty,customerList,customerDetail,blacklist,ordersBoard,"
                    + "orderDetail,deliveryOrchestration,complaints,publicContentEditor,brandsManagement,"
                    + "legalEntitiesManagement,outletsManagement,kitchensManagement,inventory,usersManagement,"
                    + "rolesManagement,scopesManagement,hiringPostEditor,applicationsList,applicationDetail,"
                    + "employeeList,employeeDetail,employeeForm,payroll,hireWorkflow,terminationWorkflow,hrRequests,"
                    + "auditEvents,securityEvents,reports,taxSimulator,settings,purchasing,waste,attendance,accounting,"
                    + "notifications,integrations,platformOrders,products,authPolicy";
    private final String issuer;
    private final String managementClientId;
    private final List<String> availableModules;
    @Value("${ikal.auth.mode:oidc}")
    private String authenticationMode = "oidc";

    public RuntimeConfigController(
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuer,
            @Value("${ikal.auth.management-spa-client-id:ikal-management-spa}") String managementClientId,
            @Value("${ikal.runtime.available-modules:" + DEFAULT_AVAILABLE_MODULES + "}") String availableModules) {
        this.issuer = stripTrailingSlash(Objects.requireNonNull(issuer));
        this.managementClientId = Objects.requireNonNull(managementClientId);
        this.availableModules = Arrays.stream(Objects.requireNonNull(availableModules).split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .distinct()
                .sorted()
                .toList();
    }

    @GetMapping
    public ApiResponse<RuntimeConfigResponse> getRuntimeConfig() {
        return ApiResponse.success(new RuntimeConfigResponse(
                issuer,
                managementClientId,
                issuer + "/protocol/openid-connect/auth",
                issuer + "/protocol/openid-connect/token",
                issuer + "/protocol/openid-connect/logout",
                "S256",
                availableModules,
                authenticationMode));
    }

    private static String stripTrailingSlash(String value) {
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    public record RuntimeConfigResponse(
            String issuer,
            String managementClientId,
            String authorizationEndpoint,
            String tokenEndpoint,
            String endSessionEndpoint,
            String pkceMethod,
            List<String> availableModules,
            String authenticationMode) {
    }
}
