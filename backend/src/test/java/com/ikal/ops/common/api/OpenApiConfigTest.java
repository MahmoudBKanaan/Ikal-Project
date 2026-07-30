package com.ikal.ops.common.api;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.models.GroupedOpenApi;
import org.junit.jupiter.api.Test;

class OpenApiConfigTest {

    private final OpenApiConfig config = new OpenApiConfig();

    @Test
    void openApiMetadataDescribesIkalApi() {
        OpenAPI openAPI = config.ikalOpenApi();

        assertThat(openAPI.getInfo().getTitle()).isEqualTo("Ikal Operations Management API");
        assertThat(openAPI.getInfo().getVersion()).isEqualTo("0.1.0");
        assertThat(openAPI.getInfo().getDescription()).contains("modular monolith");
        assertThat(openAPI.getInfo().getContact().getName()).isEqualTo("Ikal Operations Management");
    }

    @Test
    void openApiDeclaresJwtBearerSecurityScheme() {
        OpenAPI openAPI = config.ikalOpenApi();

        SecurityScheme scheme = openAPI.getComponents()
                .getSecuritySchemes()
                .get(OpenApiConfig.BEARER_AUTH);

        assertThat(scheme.getType()).isEqualTo(SecurityScheme.Type.HTTP);
        assertThat(scheme.getScheme()).isEqualTo("bearer");
        assertThat(scheme.getBearerFormat()).isEqualTo("JWT");
        assertThat(scheme.getDescription()).contains("OAuth2/OIDC JWT");
        assertThat(openAPI.getSecurity().getFirst()).containsKey(OpenApiConfig.BEARER_AUTH);
    }

    @Test
    void openApiDeclaresV1ServerAndExternalDocumentation() {
        OpenAPI openAPI = config.ikalOpenApi();

        assertThat(openAPI.getServers()).singleElement().satisfies(server -> {
            assertThat(server.getUrl()).isEqualTo(OpenApiConfig.API_BASE_PATH);
            assertThat(server.getDescription()).contains("API v1");
        });
        assertThat(openAPI.getExternalDocs().getDescription()).contains("backend documentation");
        assertThat(openAPI.getExternalDocs().getUrl()).isEqualTo("/docs");
    }

    @Test
    void openApiDeclaresKnowledgeBaseModuleTags() {
        OpenAPI openAPI = config.ikalOpenApi();

        assertThat(openAPI.getTags())
                .extracting(tag -> tag.getName())
                .containsExactly(
                        "Foundation",
                        "Security and Audit",
                        "Organization",
                        "Product Menu Recipe",
                        "Orders and Kitchen",
                        "Inventory Purchasing Waste",
                        "Accounting VAT ZATCA",
                        "HR Attendance Payroll",
                        "CRM Loyalty Wallet Coupons",
                        "Marketing Social Complaints",
                        "Analytics Bottlenecks",
                        "Integration File Notification DevProject");
    }

    @Test
    void groupedOpenApiScopesDocumentationToV1ApiPath() {
        GroupedOpenApi group = config.ikalApiV1Group();

        assertThat(group.getGroup()).isEqualTo(OpenApiConfig.API_GROUP);
        assertThat(group.getPathsToMatch()).containsExactly(OpenApiConfig.API_BASE_PATH + "/**");
    }

    @Test
    void publicOpenApiGroupContainsOnlySkbPublicApiPaths() {
        GroupedOpenApi group = config.ikalPublicApiV1Group();

        assertThat(group.getGroup()).isEqualTo(OpenApiConfig.PUBLIC_API_GROUP);
        assertThat(group.getDisplayName()).isEqualTo("Ikal Public API v1");
        assertThat(group.getPathsToMatch()).containsExactly(OpenApiConfig.PUBLIC_API_PATH);
        assertThat(group.getPathsToExclude()).isNullOrEmpty();
    }

    @Test
    void internalOpenApiGroupExcludesPublicApiPaths() {
        GroupedOpenApi group = config.ikalInternalApiV1Group();

        assertThat(group.getGroup()).isEqualTo(OpenApiConfig.INTERNAL_API_GROUP);
        assertThat(group.getDisplayName()).isEqualTo("Ikal Internal API v1");
        assertThat(group.getPathsToMatch()).containsExactly(OpenApiConfig.API_BASE_PATH + "/**");
        assertThat(group.getPathsToExclude()).containsExactly(OpenApiConfig.PUBLIC_API_PATH);
    }

    @Test
    void publicAndInternalDocumentationGroupsAreStableAndDisjointByPath() {
        GroupedOpenApi publicApi = config.ikalPublicApiV1Group();
        GroupedOpenApi internalApi = config.ikalInternalApiV1Group();

        assertThat(publicApi.getGroup()).isNotEqualTo(internalApi.getGroup());
        assertThat(internalApi.getPathsToExclude()).containsAll(publicApi.getPathsToMatch());
    }

    @Test
    void groupCustomizersDescribeAudienceAndPublicContractHasNoGlobalBearerRequirement() {
        OpenAPI publicContract = config.ikalOpenApi();
        config.ikalPublicApiV1Group().getOpenApiCustomizers()
                .forEach(customizer -> customizer.customise(publicContract));

        assertThat(publicContract.getInfo().getTitle()).isEqualTo("Ikal Public API");
        assertThat(publicContract.getInfo().getDescription()).contains("Public brand", "SKB v3");
        assertThat(publicContract.getSecurity()).isEmpty();

        OpenAPI internalContract = config.ikalOpenApi();
        config.ikalInternalApiV1Group().getOpenApiCustomizers()
                .forEach(customizer -> customizer.customise(internalContract));

        assertThat(internalContract.getInfo().getTitle()).isEqualTo("Ikal Internal API");
        assertThat(internalContract.getInfo().getDescription()).contains("management", "security", "audit");
        assertThat(internalContract.getSecurity()).singleElement()
                .satisfies(requirement -> assertThat(requirement).containsKey(OpenApiConfig.BEARER_AUTH));
    }
}
