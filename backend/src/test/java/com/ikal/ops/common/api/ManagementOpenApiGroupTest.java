package com.ikal.ops.common.api;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.OpenAPI;
import java.util.Set;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springdoc.core.models.GroupedOpenApi;

@Tag("architecture")
class ManagementOpenApiGroupTest {
    private final OpenApiConfig config = new OpenApiConfig();

    @Test
    void managementGroupUsesDedicatedStableIdentityAndBearerSecurity() {
        GroupedOpenApi group = config.ikalManagementApiV1Group();
        OpenAPI contract = config.ikalOpenApi();
        group.getOpenApiCustomizers().forEach(customizer -> customizer.customise(contract));

        assertThat(group.getGroup()).isEqualTo(OpenApiConfig.MANAGEMENT_API_GROUP);
        assertThat(group.getDisplayName()).isEqualTo("Ikal IFM Management API v1");
        assertThat(contract.getInfo().getTitle()).isEqualTo("Ikal IFM Management API");
        assertThat(contract.getInfo().getDescription()).contains("Authenticated IFM");
        assertThat(contract.getSecurity()).singleElement()
                .satisfies(requirement -> assertThat(requirement)
                        .containsKey(OpenApiConfig.BEARER_AUTH));
    }

    @Test
    void managementGroupContainsEverySkbIfmRouteFamily() {
        assertThat(OpenApiConfig.MANAGEMENT_API_PATHS).containsExactly(
                "/api/v1/legal-entities/**",
                "/api/v1/brands/**",
                "/api/v1/outlets/**",
                "/api/v1/kitchens/**",
                "/api/v1/menus/**",
                "/api/v1/menu/**",
                "/api/v1/orders/**",
                "/api/v1/payments/**",
                "/api/v1/ratings/**",
                "/api/v1/delivery/**",
                "/api/v1/deliveries/**",
                "/api/v1/complaints/**",
                "/api/v1/customers/**",
                "/api/v1/content/**",
                "/api/v1/recruitment/**",
                "/api/v1/hr/**",
                "/api/v1/security/**",
                "/api/v1/audit/**",
                "/api/v1/accounting/**",
                "/api/v1/inventory/**",
                "/api/v1/purchasing/**",
                "/api/v1/waste/**",
                "/api/v1/payroll/**",
                "/api/v1/notifications/**",
                "/api/v1/integrations/**",
                "/api/v1/platform-orders/**",
                "/api/v1/files/**",
                "/api/v1/reports/**",
                "/api/v1/products/**",
                "/api/v1/attendance/**",
                "/api/v1/blacklist-cases/**",
                "/api/v1/coupons/**",
                "/api/v1/dashboard/**",
                "/api/v1/loyalty/**",
                "/api/v1/organization/**",
                "/api/v1/promotions/**",
                "/api/v1/wallet/**",
                "/api/v1/tax/**",
                "/api/v1/vat/**",
                "/api/v1/zatca/**",
                "/api/v1/dev/**");
        assertThat(config.ikalManagementApiV1Group().getPathsToMatch())
                .containsExactly(OpenApiConfig.MANAGEMENT_API_PATHS);
    }

    @Test
    void managementGroupCannotExposeNonManagementRouteFamilies() {
        Set<String> managementPaths = Set.of(OpenApiConfig.MANAGEMENT_API_PATHS);

        assertThat(managementPaths)
                .doesNotContain("/api/v1/public/**", "/api/v1/customer/**",
                        "/api/v1/auth/**", "/api/v1/webhooks/**",
                        "/api/v1/platform/**");
        assertThat(managementPaths)
                .allSatisfy(path -> assertThat(path).startsWith(OpenApiConfig.API_BASE_PATH + "/"));
    }
}
