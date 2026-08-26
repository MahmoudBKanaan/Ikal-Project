package com.ikal.ops.common.api;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.media.Schema;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springdoc.core.models.GroupedOpenApi;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

    public static final String BEARER_AUTH = "bearerAuth";
    public static final String API_GROUP = "ikal-api-v1";
    public static final String PUBLIC_API_GROUP = "ikal-public-api-v1";
    public static final String INTERNAL_API_GROUP = "ikal-internal-api-v1";
    public static final String MANAGEMENT_API_GROUP = "ikal-management-api-v1";
    public static final String API_BASE_PATH = "/api/v1";
    public static final String PUBLIC_API_PATH = API_BASE_PATH + "/public/**";
    public static final String[] MANAGEMENT_API_PATHS = {
            API_BASE_PATH + "/legal-entities/**",
            API_BASE_PATH + "/brands/**",
            API_BASE_PATH + "/outlets/**",
            API_BASE_PATH + "/kitchens/**",
            API_BASE_PATH + "/menus/**",
            API_BASE_PATH + "/menu/**",
            API_BASE_PATH + "/orders/**",
            API_BASE_PATH + "/payments/**",
            API_BASE_PATH + "/ratings/**",
            API_BASE_PATH + "/delivery/**",
            API_BASE_PATH + "/deliveries/**",
            API_BASE_PATH + "/complaints/**",
            API_BASE_PATH + "/customers/**",
            API_BASE_PATH + "/content/**",
            API_BASE_PATH + "/recruitment/**",
            API_BASE_PATH + "/hr/**",
            API_BASE_PATH + "/security/**",
            API_BASE_PATH + "/audit/**",
            API_BASE_PATH + "/accounting/**",
            API_BASE_PATH + "/inventory/**",
            API_BASE_PATH + "/purchasing/**",
            API_BASE_PATH + "/waste/**",
            API_BASE_PATH + "/payroll/**",
            API_BASE_PATH + "/notifications/**",
            API_BASE_PATH + "/integrations/**",
            API_BASE_PATH + "/platform-orders/**",
            API_BASE_PATH + "/files/**",
            API_BASE_PATH + "/reports/**",
            API_BASE_PATH + "/products/**",
            API_BASE_PATH + "/attendance/**",
            API_BASE_PATH + "/blacklist-cases/**",
            API_BASE_PATH + "/coupons/**",
            API_BASE_PATH + "/dashboard/**",
            API_BASE_PATH + "/loyalty/**",
            API_BASE_PATH + "/organization/**",
            API_BASE_PATH + "/promotions/**",
            API_BASE_PATH + "/wallet/**",
            API_BASE_PATH + "/tax/**",
            API_BASE_PATH + "/vat/**",
            API_BASE_PATH + "/zatca/**",
            API_BASE_PATH + "/dev/**"
    };
    private static final Set<String> STORAGE_ONLY_SECRET_FIELDS = Set.of(
            "passwordhash", "otphash", "tokenhash", "secrethash", "privatekey", "secretkey", "clientsecret");

    @Bean
    OpenAPI ikalOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Ikal Operations Management API")
                        .version("0.1.0")
                        .description("REST API for the Ikal Operations Management modular monolith.")
                        .contact(new Contact().name("Ikal Operations Management")))
                .servers(List.of(new Server()
                        .url(API_BASE_PATH)
                        .description("Ikal Operations Management API v1")))
                .tags(List.of(
                        tag("Foundation", "Common API envelope, health, request context, localization, and platform concerns."),
                        tag("Security and Audit", "Authentication, permissions, scopes, and audit traceability."),
                        tag("Organization", "Company, legal entity, brand, outlet, kitchen, department, and cost center scope."),
                        tag("Product Menu Recipe", "Products, menus, recipes, modifiers, and sales channels."),
                        tag("Orders and Kitchen", "Order lifecycle, refunds, kitchen routing, delivery, and state transitions."),
                        tag("Inventory Purchasing Waste", "Inventory, purchasing, suppliers, transfers, stock counts, and waste."),
                        tag("Accounting VAT ZATCA", "Accounting, VAT, invoices, credit/debit notes, and ZATCA submissions."),
                        tag("HR Attendance Payroll", "Employees, attendance, scheduling, leave, payroll, and approvals."),
                        tag("CRM Loyalty Wallet Coupons", "Customers, loyalty, wallet, coupons, referrals, and consent."),
                        tag("Marketing Social Complaints", "Campaigns, social integrations, complaints, and compensation."),
                        tag("Analytics Bottlenecks", "Executive analytics, KPIs, snapshots, and bottleneck detection."),
                        tag("Integration File Notification DevProject", "External integrations, files, notifications, and internal dev projects.")))
                .externalDocs(new ExternalDocumentation()
                        .description("Ikal Operations Management backend documentation")
                        .url("/docs"))
                .components(apiComponents())
                .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH));
    }

    @Bean
    ManagementOperationContractCustomizer managementOperationContractCustomizer() {
        return new ManagementOperationContractCustomizer();
    }

    @Bean
    GroupedOpenApi ikalApiV1Group() {
        return GroupedOpenApi.builder()
                .group(API_GROUP)
                .pathsToMatch(API_BASE_PATH + "/**")
                .addOperationCustomizer(managementOperationContractCustomizer())
                .build();
    }

    /** Public catalogue, content, recruitment and form endpoints from SKB section 31.5. */
    @Bean
    GroupedOpenApi ikalPublicApiV1Group() {
        return GroupedOpenApi.builder()
                .group(PUBLIC_API_GROUP)
                .displayName("Ikal Public API v1")
                .pathsToMatch(PUBLIC_API_PATH)
                .addOpenApiCustomizer(api -> {
                    api.getInfo().title("Ikal Public API");
                    api.getInfo().description(
                            "Public brand, menu, content, recruitment, and form endpoints defined by SKB v3.");
                    api.setSecurity(List.of());
                })
                .build();
    }

    /** Authenticated customer, management, security, organization, and audit endpoints. */
    @Bean
    GroupedOpenApi ikalInternalApiV1Group() {
        return GroupedOpenApi.builder()
                .group(INTERNAL_API_GROUP)
                .displayName("Ikal Internal API v1")
                .pathsToMatch(API_BASE_PATH + "/**")
                .pathsToExclude(PUBLIC_API_PATH)
                .addOperationCustomizer(managementOperationContractCustomizer())
                .addOpenApiCustomizer(api -> {
                    api.getInfo().title("Ikal Internal API");
                    api.getInfo().description(
                            "Authenticated customer, workforce, management, security, organization, and audit APIs.");
                })
                .build();
    }

    /** IFM-facing management surface defined by the SKB management MVP. */
    @Bean
    GroupedOpenApi ikalManagementApiV1Group() {
        return GroupedOpenApi.builder()
                .group(MANAGEMENT_API_GROUP)
                .displayName("Ikal IFM Management API v1")
                .pathsToMatch(MANAGEMENT_API_PATHS)
                .addOperationCustomizer(managementOperationContractCustomizer())
                .addOpenApiCustomizer(api -> {
                    api.getInfo().title("Ikal IFM Management API");
                    api.getInfo().description(
                            "Authenticated IFM operations, content, recruitment, HR, security, and audit APIs.");
                })
                .build();
    }

    /** Prevents persistence secrets and credential examples from leaking through generated schemas. */
    @Bean
    OpenApiCustomizer sensitiveOpenApiSchemaSanitizer() {
        return api -> {
            if (api.getComponents() == null || api.getComponents().getSchemas() == null) return;
            api.getComponents().getSchemas().values().forEach(OpenApiConfig::sanitizeSchema);
        };
    }

    @SuppressWarnings("rawtypes")
    private static void sanitizeSchema(Schema schema) {
        if (schema == null || schema.getProperties() == null) return;
        Map<String, Schema> properties = schema.getProperties();
        properties.entrySet().removeIf(entry ->
                STORAGE_ONLY_SECRET_FIELDS.contains(normalizeFieldName(String.valueOf(entry.getKey()))));
        properties.forEach((name, field) -> {
            String normalized = normalizeFieldName(String.valueOf(name));
            if (isCredentialField(normalized)) {
                field.setExample(null);
                field.setDefault(null);
                field.setFormat("password");
                field.setDescription("Sensitive value; examples and implementation details are intentionally omitted.");
            }
            sanitizeSchema(field);
        });
    }

    private static boolean isCredentialField(String name) {
        return name.equals("password") || name.equals("otp") || name.equals("token")
                || name.endsWith("token") || name.endsWith("secret");
    }

    private static String normalizeFieldName(String name) {
        return name.replace("_", "").replace("-", "").toLowerCase(Locale.ROOT);
    }

    private static Components apiComponents() {
        Components components = new Components().addSecuritySchemes(
                BEARER_AUTH, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("OAuth2/OIDC JWT bearer token."));
        ModelConverters.getInstance().read(ApiResponse.class)
                .forEach(components::addSchemas);
        return components;
    }

    private Tag tag(String name, String description) {
        return new Tag().name(name).description(description);
    }
}
