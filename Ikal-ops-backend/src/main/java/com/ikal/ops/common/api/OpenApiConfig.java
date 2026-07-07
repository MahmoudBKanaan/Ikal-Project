package com.ikal.ops.common.api;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.List;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

    public static final String BEARER_AUTH = "bearerAuth";
    public static final String API_GROUP = "ikal-api-v1";
    public static final String API_BASE_PATH = "/api/v1";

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
                        tag("Orders and Kitchen", "Order lifecycle, refunds, kitchen tickets, delivery, and state transitions."),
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
                .components(new Components()
                        .addSecuritySchemes(BEARER_AUTH, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("OAuth2/OIDC JWT bearer token.")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH));
    }

    @Bean
    GroupedOpenApi ikalApiV1Group() {
        return GroupedOpenApi.builder()
                .group(API_GROUP)
                .pathsToMatch(API_BASE_PATH + "/**")
                .build();
    }

    private Tag tag(String name, String description) {
        return new Tag().name(name).description(description);
    }
}
