package com.ikal.ops.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.actuate.autoconfigure.health.HealthEndpointAutoConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.autoconfigure.security.oauth2.resource.servlet.OAuth2ResourceServerAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest(
        classes = SecurityConfigWebTest.TestApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "management.endpoints.web.exposure.include=health,info,metrics",
                "management.endpoint.health.probes.enabled=true",
                "management.health.ping.enabled=true",
                "management.health.redis.enabled=false",
                "management.endpoint.health.group.liveness.include=ping",
                "spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:18080/realms/ikal-test",
                "ikal.cors.allowed-origins=http://localhost:3000,http://localhost:5173"
        })
@AutoConfigureMockMvc
class SecurityConfigWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void permitsActuatorHealthRootAndProbeEndpoints() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mockMvc.perform(get("/actuator/health/liveness")).andExpect(status().isOk());
    }

    @Test
    void publicOperationalEndpointsAreReadOnly() throws Exception {
        mockMvc.perform(post("/actuator/info")).andExpect(status().isUnauthorized());
    }

    @Test
    void protectsNonPublicActuatorEndpointsWithJwt() throws Exception {
        mockMvc.perform(get("/actuator/metrics")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/actuator/metrics").with(jwt())).andExpect(status().isOk());
    }

    @Test
    void requiresJwtForApiRequests() throws Exception {
        mockMvc.perform(get("/api/v1/security-test")).andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointSurfaceRejectsAnonymousRequests() throws Exception {
        for (Endpoint endpoint : protectedEndpoints()) {
            mockMvc.perform(request(endpoint.method(), endpoint.path()))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Test
    void acceptsJwtForAuthenticatedApiRequests() throws Exception {
        mockMvc.perform(get("/api/v1/security-test").with(jwt())).andExpect(status().isOk());
    }

    @Test
    void rejectsBearerTokenWhenJwtDecoderRejectsIt() throws Exception {
        mockMvc.perform(get("/api/v1/security-test").header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void keepsApiStatelessAndCsrfDisabledForJwtRequests() throws Exception {
        mockMvc.perform(post("/api/v1/security-test").with(jwt())).andExpect(status().isOk());
    }

    @Test
    void deniesAuthenticatedRequestsOutsideDeclaredEndpointSurface() throws Exception {
        mockMvc.perform(get("/internal/security-test").with(jwt())).andExpect(status().isForbidden());
    }

    @Test
    void deniesSecurityUserReadWhenJwtLacksRequiredPermission() throws Exception {
        mockMvc.perform(get("/api/v1/security/users").with(jwt()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/security/users")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.role.read"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void allowsSecurityUserReadWithRequiredPermission() throws Exception {
        mockMvc.perform(get("/api/v1/security/users")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.user.read"))))
                .andExpect(status().isOk());
    }

    @Test
    void deniesSecurityUserWritesWhenJwtOnlyHasReadPermission() throws Exception {
        mockMvc.perform(post("/api/v1/security/users")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.user.read"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/security/users/00000000-0000-0000-0000-000000000001")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.user.read"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/security/users/00000000-0000-0000-0000-000000000001/roles")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.user.read"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void allowsSecurityUserWritesWithManagePermission() throws Exception {
        mockMvc.perform(post("/api/v1/security/users")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.user.manage"))))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/security/users/00000000-0000-0000-0000-000000000001")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.user.manage"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/security/users/00000000-0000-0000-0000-000000000001/roles")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.user.manage"))))
                .andExpect(status().isOk());
    }

    @Test
    void deniesRoleAndScopeAdministrationWhenJwtLacksRequiredPermission() throws Exception {
        mockMvc.perform(get("/api/v1/security/roles")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.user.read"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/security/roles")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.role.read"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/security/users/00000000-0000-0000-0000-000000000001/scopes")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.user.manage"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void allowsRoleAndScopeAdministrationWithRequiredPermission() throws Exception {
        mockMvc.perform(get("/api/v1/security/roles")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.role.read"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/security/roles")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.role.manage"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/security/users/00000000-0000-0000-0000-000000000001/scopes")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.scope.manage"))))
                .andExpect(status().isOk());
    }

    @Test
    void deniesAuditEndpointsWhenJwtLacksRequiredPermission() throws Exception {
        mockMvc.perform(post("/api/v1/audit/events/search")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.user.read"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/audit/events/00000000-0000-0000-0000-000000000001")
                        .with(jwt().authorities(new SimpleGrantedAuthority("audit.security.read"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/audit/security-events/search")
                        .with(jwt().authorities(new SimpleGrantedAuthority("audit.read"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void allowsAuditEndpointsWithRequiredPermission() throws Exception {
        mockMvc.perform(post("/api/v1/audit/events/search")
                        .with(jwt().authorities(new SimpleGrantedAuthority("audit.read"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/audit/events/00000000-0000-0000-0000-000000000001")
                        .with(jwt().authorities(new SimpleGrantedAuthority("audit.read"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/audit/security-events/search")
                        .with(jwt().authorities(new SimpleGrantedAuthority("audit.security.read"))))
                .andExpect(status().isOk());
    }

    @Test
    void deniesOrganizationEndpointsWhenJwtLacksRequiredPermission() throws Exception {
        mockMvc.perform(get("/api/v1/ikal/company")
                        .with(jwt().authorities(new SimpleGrantedAuthority("organization.department.read"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/ikal/company")
                        .with(jwt().authorities(new SimpleGrantedAuthority("organization.company.read"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/departments")
                        .with(jwt().authorities(new SimpleGrantedAuthority("organization.company.read"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/departments")
                        .with(jwt().authorities(new SimpleGrantedAuthority("organization.department.read"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/cost-centers")
                        .with(jwt().authorities(new SimpleGrantedAuthority("organization.department.read"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/cost-centers")
                        .with(jwt().authorities(new SimpleGrantedAuthority("accounting.cost_center.read"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void allowsOrganizationEndpointsWithRequiredPermission() throws Exception {
        mockMvc.perform(get("/api/v1/ikal/company")
                        .with(jwt().authorities(new SimpleGrantedAuthority("organization.company.read"))))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/ikal/company")
                        .with(jwt().authorities(new SimpleGrantedAuthority("organization.company.manage"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/departments")
                        .with(jwt().authorities(new SimpleGrantedAuthority("organization.department.read"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/departments")
                        .with(jwt().authorities(new SimpleGrantedAuthority("organization.department.manage"))))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/departments/00000000-0000-0000-0000-000000000001")
                        .with(jwt().authorities(new SimpleGrantedAuthority("organization.department.manage"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/cost-centers")
                        .with(jwt().authorities(new SimpleGrantedAuthority("accounting.cost_center.read"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/cost-centers")
                        .with(jwt().authorities(new SimpleGrantedAuthority("accounting.cost_center.manage"))))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/cost-centers/00000000-0000-0000-0000-000000000001")
                        .with(jwt().authorities(new SimpleGrantedAuthority("accounting.cost_center.manage"))))
                .andExpect(status().isOk());
    }

    @Test
    void allowsCorsPreflightFromConfiguredOrigin() throws Exception {
        mockMvc.perform(options("/api/v1/security-test")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "Authorization,Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));
    }

    @Test
    void rejectsCorsPreflightFromOriginOutsideAllowlist() throws Exception {
        mockMvc.perform(options("/api/v1/security-test")
                        .header("Origin", "https://evil.example")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "Authorization,Content-Type"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    private static List<Endpoint> protectedEndpoints() {
        return List.of(
                new Endpoint(HttpMethod.GET, "/api/v1/security-test"),
                new Endpoint(HttpMethod.POST, "/api/v1/security-test"),
                new Endpoint(HttpMethod.GET, "/api/v1/security/users"),
                new Endpoint(HttpMethod.POST, "/api/v1/security/users"),
                new Endpoint(HttpMethod.PATCH, "/api/v1/security/users/00000000-0000-0000-0000-000000000001"),
                new Endpoint(HttpMethod.POST, "/api/v1/security/users/00000000-0000-0000-0000-000000000001/roles"),
                new Endpoint(HttpMethod.POST, "/api/v1/security/users/00000000-0000-0000-0000-000000000001/scopes"),
                new Endpoint(HttpMethod.GET, "/api/v1/security/roles"),
                new Endpoint(HttpMethod.POST, "/api/v1/security/roles"),
                new Endpoint(HttpMethod.POST, "/api/v1/audit/events/search"),
                new Endpoint(HttpMethod.GET, "/api/v1/audit/events/00000000-0000-0000-0000-000000000001"),
                new Endpoint(HttpMethod.POST, "/api/v1/audit/security-events/search"),
                new Endpoint(HttpMethod.GET, "/api/v1/ikal/company"),
                new Endpoint(HttpMethod.PATCH, "/api/v1/ikal/company"),
                new Endpoint(HttpMethod.GET, "/api/v1/departments"),
                new Endpoint(HttpMethod.POST, "/api/v1/departments"),
                new Endpoint(HttpMethod.PATCH, "/api/v1/departments/00000000-0000-0000-0000-000000000001"),
                new Endpoint(HttpMethod.GET, "/api/v1/cost-centers"),
                new Endpoint(HttpMethod.POST, "/api/v1/cost-centers"),
                new Endpoint(HttpMethod.PATCH, "/api/v1/cost-centers/00000000-0000-0000-0000-000000000001"),
                new Endpoint(HttpMethod.GET, "/actuator/metrics"));
    }

    private record Endpoint(HttpMethod method, String path) {
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration(exclude = {
            DataSourceAutoConfiguration.class,
            HibernateJpaAutoConfiguration.class,
            FlywayAutoConfiguration.class
    })
    @Import({
            SecurityConfig.class,
            HealthEndpointAutoConfiguration.class,
            TestController.class
    })
    static class TestApplication {

        @Bean
        JwtDecoder jwtDecoder() {
            return token -> {
                if ("invalid-token".equals(token)) {
                    throw new BadJwtException("Invalid test token");
                }
                return Jwt.withTokenValue(token)
                        .headers(headers -> headers.putAll(Map.of("alg", "none")))
                        .claim("sub", "test-user")
                        .issuedAt(Instant.now())
                        .expiresAt(Instant.now().plusSeconds(300))
                        .build();
            };
        }
    }

    @RestController
    static class TestController {

        @GetMapping("/api/v1/security-test")
        String read() {
            return "ok";
        }

        @PostMapping("/api/v1/security-test")
        String write() {
            return "ok";
        }

        @GetMapping("/api/v1/security/users")
        String getUsers() {
            return "ok";
        }

        @PostMapping("/api/v1/security/users")
        String createUser() {
            return "ok";
        }

        @PatchMapping("/api/v1/security/users/{userId}")
        String updateUser() {
            return "ok";
        }

        @PostMapping("/api/v1/security/users/{userId}/roles")
        String assignRole() {
            return "ok";
        }

        @PostMapping("/api/v1/security/users/{userId}/scopes")
        String assignScope() {
            return "ok";
        }

        @GetMapping("/api/v1/security/roles")
        String getRoles() {
            return "ok";
        }

        @PostMapping("/api/v1/security/roles")
        String createRole() {
            return "ok";
        }

        @PostMapping("/api/v1/audit/events/search")
        String searchAuditEvents() {
            return "ok";
        }

        @GetMapping("/api/v1/audit/events/{id}")
        String getAuditEvent() {
            return "ok";
        }

        @PostMapping("/api/v1/audit/security-events/search")
        String searchSecurityEvents() {
            return "ok";
        }

        @GetMapping("/api/v1/ikal/company")
        String getCompany() {
            return "ok";
        }

        @PatchMapping("/api/v1/ikal/company")
        String updateCompany() {
            return "ok";
        }

        @GetMapping("/api/v1/departments")
        String getDepartments() {
            return "ok";
        }

        @PostMapping("/api/v1/departments")
        String createDepartment() {
            return "ok";
        }

        @PatchMapping("/api/v1/departments/{departmentId}")
        String updateDepartment() {
            return "ok";
        }

        @GetMapping("/api/v1/cost-centers")
        String getCostCenters() {
            return "ok";
        }

        @PostMapping("/api/v1/cost-centers")
        String createCostCenter() {
            return "ok";
        }

        @PatchMapping("/api/v1/cost-centers/{costCenterId}")
        String updateCostCenter() {
            return "ok";
        }

        @GetMapping("/internal/security-test")
        String internal() {
            return "forbidden";
        }
    }
}
