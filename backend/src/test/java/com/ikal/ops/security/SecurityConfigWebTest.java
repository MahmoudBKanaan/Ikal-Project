package com.ikal.ops.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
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
import com.ikal.ops.security.service.MfaRequirementResolver;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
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
                "management.health.mail.enabled=false",
                "management.endpoint.health.group.liveness.include=ping",
                "spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:18080/realms/ikal-test",
                "ikal.cors.allowed-origins=http://localhost:6002,http://localhost:6001"
        })
@AutoConfigureMockMvc
class SecurityConfigWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MfaRequirementResolver mfaRequirementResolver;

    @org.junit.jupiter.api.AfterEach
    void resetMfaResolver() {
        org.mockito.Mockito.reset(mfaRequirementResolver);
    }

    @Test
    void enforcesMfaForPrivilegedInternalRequests() throws Exception {
        org.mockito.Mockito.when(mfaRequirementResolver.currentUserRequiresMfa()).thenReturn(true);
        mockMvc.perform(get("/api/v1/security-test").with(jwt()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/security-test").with(jwt().jwt(builder ->
                        builder.claim("amr", List.of("pwd", "otp")))))
                .andExpect(status().isOk());
    }

    @Test
    void permitsActuatorHealthRootAndProbeEndpoints() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mockMvc.perform(get("/actuator/health/liveness")).andExpect(status().isOk());
    }

    @Test
    void publishesRuntimeConfigAnonymouslyWithoutSecrets() throws Exception {
        mockMvc.perform(get("/api/v1/runtime-config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.managementClientId").value("ikal-management-spa"))
                .andExpect(jsonPath("$.data.pkceMethod").value("S256"))
                .andExpect(jsonPath("$.data.availableModules").isArray())
                .andExpect(jsonPath("$.data.clientSecret").doesNotExist());
    }

    @Test
    void addsStrictSecurityHeadersToHttpsResponses() throws Exception {
        mockMvc.perform(get("/actuator/health").secure(true))
                .andExpect(status().isOk())
                .andExpect(header().string("Strict-Transport-Security",
                        "max-age=31536000 ; includeSubDomains ; preload"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Referrer-Policy", "no-referrer"))
                .andExpect(header().string("Content-Security-Policy",
                        "default-src 'none'; base-uri 'none'; frame-ancestors 'none'; form-action 'none'"))
                .andExpect(header().string("Permissions-Policy",
                        "camera=(), microphone=(), geolocation=(), payment=(), usb=(), browsing-topics=()"))
                .andExpect(header().string("Cross-Origin-Resource-Policy", "same-origin"))
                .andExpect(header().string("Cross-Origin-Opener-Policy", "same-origin"));
    }

    @Test
    void doesNotSendHstsOverPlainHttpButKeepsOtherSecurityHeaders() throws Exception {
        mockMvc.perform(get("/actuator/health").secure(false))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist("Strict-Transport-Security"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Content-Security-Policy",
                        "default-src 'none'; base-uri 'none'; frame-ancestors 'none'; form-action 'none'"));
    }

    @Test
    void allowsPublicCategoryIconsToBeEmbeddedByTheSpa() throws Exception {
        mockMvc.perform(get(
                        "/api/v1/public/menu-categories/00000000-0000-0000-0000-000000000001/icon"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cross-Origin-Resource-Policy", "cross-origin"));
    }

    @Test
    void allowsPublicMenuImagesToBeEmbeddedByTheSpa() throws Exception {
        mockMvc.perform(get(
                        "/api/v1/public/menu-items/00000000-0000-0000-0000-000000000001/image"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cross-Origin-Resource-Policy", "cross-origin"));

        mockMvc.perform(get("/catalog/v1/luqma/images/01.webp"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cross-Origin-Resource-Policy", "cross-origin"));
    }

    @Test
    void addsSecurityHeadersToUnauthorizedResponses() throws Exception {
        assertRequiredSecurityHeaders(mockMvc.perform(
                get("/api/v1/security-test").secure(true)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void addsSecurityHeadersToPermissionDeniedResponses() throws Exception {
        assertRequiredSecurityHeaders(mockMvc.perform(
                get("/api/v1/security/users").secure(true).with(jwt())))
                .andExpect(status().isForbidden());
    }

    @Test
    void publicOperationalEndpointsAreReadOnly() throws Exception {
        mockMvc.perform(post("/actuator/info")).andExpect(status().isUnauthorized());
    }

    @Test
    void permitsKnownPublicReadApisWithoutAuthentication() throws Exception {
        List<String> publicReads = List.of(
                "/api/v1/public/brands",
                "/api/v1/public/brands/LUQMA",
                "/api/v1/public/brands/LUQMA/contact",
                "/api/v1/public/brands/LUQMA/menu",
                "/api/v1/public/menu-items/00000000-0000-0000-0000-000000000001",
                "/catalog/luqma/images/01.webp",
                "/api/v1/public/pages/about",
                "/api/v1/public/legal-documents",
                "/api/v1/public/legal-documents/PRIVACY_POLICY",
                "/api/v1/public/jobs",
                "/api/v1/public/jobs/00000000-0000-0000-0000-000000000001");

        for (String path : publicReads) {
            mockMvc.perform(get(path)).andExpect(status().isOk());
        }
    }

    @Test
    void permitsOnlyReviewedAnonymousPublicFormWrites() throws Exception {
        List<String> reviewedWrites = List.of(
                "/api/v1/public/contact-messages",
                "/api/v1/public/job-applications",
                "/api/v1/public/job-applications/cv/upload-request",
                "/api/v1/public/job-applications/cv/upload-request/"
                        + "00000000-0000-0000-0000-000000000001/complete");

        for (String path : reviewedWrites) {
            mockMvc.perform(post(path)).andExpect(status().isOk());
        }

        mockMvc.perform(post("/api/v1/public/brands"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/v1/public/jobs/"
                        + "00000000-0000-0000-0000-000000000001"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/public/job-applications/export"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void permitsPublicAuthenticationFlowsWithoutPriorAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/auth/login")).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/auth/customer/login"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/auth/otp/request")).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/auth/otp/verify")).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/auth/otp/whatsapp/request")).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/auth/otp/whatsapp/verify")).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/auth/password-reset/request")).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/auth/password-reset/confirm")).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/auth/refresh")).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/auth/logout")).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/auth/biometric/challenge")).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/auth/biometric/login")).andExpect(status().isOk());
    }

    @Test
    void keepsCredentialAuthenticationEndpointsPostOnly() throws Exception {
        mockMvc.perform(get("/api/v1/auth/register")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/auth/login")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/auth/logout")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/auth/refresh")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/auth/password-reset/request")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/auth/password-reset/confirm")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/auth/otp/request")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/auth/otp/verify")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/auth/oauth/google")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/auth/oauth/apple")).andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsAlternateMethodsForEveryAnonymousAuthenticationEndpoint() throws Exception {
        List<String> anonymousAuthEndpoints = List.of(
                "/api/v1/auth/register",
                "/api/v1/auth/login",
                "/api/v1/auth/customer/login",
                "/api/v1/auth/otp/request",
                "/api/v1/auth/otp/verify",
                "/api/v1/auth/otp/whatsapp/request",
                "/api/v1/auth/otp/whatsapp/verify",
                "/api/v1/auth/password-reset/request",
                "/api/v1/auth/password-reset/confirm",
                "/api/v1/auth/refresh",
                "/api/v1/auth/logout",
                "/api/v1/auth/biometric/challenge",
                "/api/v1/auth/biometric/login");

        for (String endpoint : anonymousAuthEndpoints) {
            for (HttpMethod method : List.of(HttpMethod.GET, HttpMethod.PUT,
                    HttpMethod.PATCH, HttpMethod.DELETE)) {
                mockMvc.perform(request(method, endpoint))
                        .andExpect(status().isUnauthorized())
                        .andExpect(jsonPath("$.error.code")
                                .value("security.authentication_failed"));
            }
        }
    }

    @Test
    void publicAuthenticationAllowlistDoesNotMatchLookalikeOrNestedPaths() throws Exception {
        List<String> nonAllowlistedPaths = List.of(
                "/api/v1/auth",
                "/api/v1/auth/login/admin",
                "/api/v1/auth/register/confirm",
                "/api/v1/auth/otp/request/retry",
                "/api/v1/auth/password-reset",
                "/api/v1/auth/refresh/reuse",
                "/api/v1/auth/logout/all");

        for (String path : nonAllowlistedPaths) {
            mockMvc.perform(post(path))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error.code")
                            .value("security.authentication_failed"));
        }
    }

    @Test
    void oauthIdentityAttachmentRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/auth/oauth/google"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/auth/oauth/apple"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/oauth/google").with(jwt()))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/auth/oauth/apple").with(jwt()))
                .andExpect(status().isOk());
    }

    @Test
    void protectsNonPublicActuatorEndpointsWithJwt() throws Exception {
        mockMvc.perform(get("/actuator/metrics")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/actuator/metrics").with(jwt())).andExpect(status().isOk());
    }

    @Test
    void requiresJwtForApiRequests() throws Exception {
        mockMvc.perform(get("/api/v1/security-test"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("security.authentication_failed"))
                .andExpect(jsonPath("$.error.message").value("Authentication failed."));
    }

    @Test
    void customerComplaintReadAndCreateRejectAnonymousRequests() throws Exception {
        mockMvc.perform(get("/api/v1/customer/complaints"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/customer/complaints")
                        .contentType("application/json").content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void customerAccountScreensRejectAnonymousDataRequests() throws Exception {
        mockMvc.perform(get("/api/v1/customer/profile"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/customer/orders"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/customer/loyalty"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedJwtReachesCustomerComplaintSurfaceWithoutManagementAuthority() throws Exception {
        mockMvc.perform(get("/api/v1/customer/complaints").with(jwt()))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/customer/complaints").with(jwt())
                        .contentType("application/json").content("{}"))
                .andExpect(status().isOk());
    }

    @Test
    void protectedEndpointSurfaceRejectsAnonymousRequests() throws Exception {
        for (Endpoint endpoint : protectedEndpoints()) {
            mockMvc.perform(request(endpoint.method(), endpoint.path()))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Test
    void managementModuleNamespacesRejectAnonymousRequestsThroughAuthenticatedCatchAll()
            throws Exception {
        List<Endpoint> managementEndpoints = List.of(
                new Endpoint(HttpMethod.GET, "/api/v1/brands"),
                new Endpoint(HttpMethod.GET, "/api/v1/orders"),
                new Endpoint(HttpMethod.GET, "/api/v1/complaints"),
                new Endpoint(HttpMethod.GET, "/api/v1/recruitment/jobs"),
                new Endpoint(HttpMethod.GET, "/api/v1/recruitment/applications"),
                new Endpoint(HttpMethod.GET, "/api/v1/hr/employees"),
                new Endpoint(HttpMethod.GET, "/api/v1/hr/requests"),
                new Endpoint(HttpMethod.GET, "/api/v1/content/contact-messages"),
                new Endpoint(HttpMethod.GET, "/api/v1/integrations/accounts"),
                new Endpoint(HttpMethod.GET, "/api/v1/notifications/templates"));

        for (Endpoint endpoint : managementEndpoints) {
            mockMvc.perform(request(endpoint.method(), endpoint.path()))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error.code")
                            .value("security.authentication_failed"));
        }
    }

    @Test
    void acceptsJwtForAuthenticatedApiRequests() throws Exception {
        mockMvc.perform(get("/api/v1/security-test").with(jwt())).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/auth/oauth/google").with(jwt())).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/auth/oauth/apple").with(jwt())).andExpect(status().isOk());
    }

    @Test
    void rejectsBearerTokenWhenJwtDecoderRejectsIt() throws Exception {
        String body = mockMvc.perform(get("/api/v1/security-test")
                        .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("security.authentication_failed"))
                .andExpect(jsonPath("$.error.message").value("Authentication failed."))
                .andReturn().getResponse().getContentAsString();

        org.assertj.core.api.Assertions.assertThat(body)
                .doesNotContain("invalid-token")
                .doesNotContain("Invalid test token");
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

        mockMvc.perform(post("/api/v1/security/internal-users")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.user.read"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/security/users/00000000-0000-0000-0000-000000000001")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.user.read"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/security/users/00000000-0000-0000-0000-000000000001/roles")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.user.read"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/security/users/00000000-0000-0000-0000-000000000001/disable")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.user.read"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void allowsSecurityUserWritesWithManagePermission() throws Exception {
        mockMvc.perform(post("/api/v1/security/users")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.user.manage"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/security/internal-users")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.user.manage"))))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/security/users/00000000-0000-0000-0000-000000000001")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.user.manage"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/security/users/00000000-0000-0000-0000-000000000001/roles")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.user.manage"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/security/users/00000000-0000-0000-0000-000000000001/disable")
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

        mockMvc.perform(post("/api/v1/security/roles/00000000-0000-0000-0000-000000000001/activate")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.role.manage"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/security/scopes/00000000-0000-0000-0000-000000000201")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.scope.read"))))
                .andExpect(status().isOk());
    }

    @Test
    void protectsPermissionCatalogWithPermissionReadAuthority() throws Exception {
        mockMvc.perform(get("/api/v1/security/permissions")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.role.read"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/security/permissions")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.permission.read"))))
                .andExpect(status().isOk());
    }

    @Test
    void protectsRoleUpdateWithRoleManageAuthority() throws Exception {
        String path = "/api/v1/security/roles/00000000-0000-0000-0000-000000000001";
        mockMvc.perform(patch(path)
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.role.read"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch(path)
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.role.manage"))))
                .andExpect(status().isOk());
    }

    @Test
    void protectsRoleLifecycleAndScopeDetailWithRequiredAuthorities() throws Exception {
        String roleId = "00000000-0000-0000-0000-000000000001";
        String scopeId = "00000000-0000-0000-0000-000000000201";
        mockMvc.perform(post("/api/v1/security/roles/" + roleId + "/activate")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.role.read"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/security/roles/" + roleId + "/deactivate")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.role.read"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/security/scopes/" + scopeId)
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.role.read"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/security/roles/" + roleId + "/activate")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.role.manage"))))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/security/roles/" + roleId + "/deactivate")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.role.manage"))))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/security/scopes/" + scopeId)
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.scope.read"))))
                .andExpect(status().isOk());
    }

    @Test
    void deniesAuditEndpointsWhenJwtLacksRequiredPermission() throws Exception {
        mockMvc.perform(get("/api/v1/audit/events")
                        .with(jwt().authorities(new SimpleGrantedAuthority("security.user.read"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/audit/events/00000000-0000-0000-0000-000000000001")
                        .with(jwt().authorities(new SimpleGrantedAuthority("audit.security.read"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/audit/security-events/search")
                        .with(jwt().authorities(new SimpleGrantedAuthority("audit.read"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/audit/security-events/00000000-0000-0000-0000-000000000001/resolve")
                        .with(jwt().authorities(new SimpleGrantedAuthority("audit.security.read"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void allowsAuditEndpointsWithRequiredPermission() throws Exception {
        mockMvc.perform(get("/api/v1/audit/events")
                        .with(jwt().authorities(new SimpleGrantedAuthority("audit.read"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/audit/events/00000000-0000-0000-0000-000000000001")
                        .with(jwt().authorities(new SimpleGrantedAuthority("audit.read"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/audit/security-events/search")
                        .with(jwt().authorities(new SimpleGrantedAuthority("audit.security.read"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/audit/security-events/00000000-0000-0000-0000-000000000001/resolve")
                        .with(jwt().authorities(new SimpleGrantedAuthority("audit.security_event.resolve"))))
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

        mockMvc.perform(get("/api/v1/organization/departments")
                        .with(jwt().authorities(new SimpleGrantedAuthority("organization.company.read"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/organization/departments")
                        .with(jwt().authorities(new SimpleGrantedAuthority("organization.department.read"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/organization/cost-centres")
                        .with(jwt().authorities(new SimpleGrantedAuthority("organization.department.read"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/organization/cost-centres")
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

        mockMvc.perform(get("/api/v1/organization/departments")
                        .with(jwt().authorities(new SimpleGrantedAuthority("organization.department.read"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/organization/departments")
                        .with(jwt().authorities(new SimpleGrantedAuthority("organization.department.manage"))))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/organization/departments/00000000-0000-0000-0000-000000000001")
                        .with(jwt().authorities(new SimpleGrantedAuthority("organization.department.manage"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/organization/departments/00000000-0000-0000-0000-000000000001/activate")
                        .with(jwt().authorities(new SimpleGrantedAuthority("organization.department.manage"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/organization/cost-centres")
                        .with(jwt().authorities(new SimpleGrantedAuthority("accounting.cost_center.read"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/organization/cost-centres")
                        .with(jwt().authorities(new SimpleGrantedAuthority("accounting.cost_center.manage"))))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/organization/cost-centres/00000000-0000-0000-0000-000000000001")
                        .with(jwt().authorities(new SimpleGrantedAuthority("accounting.cost_center.manage"))))
                .andExpect(status().isOk());
    }

    @Test
    void allowsCorsPreflightFromConfiguredOrigin() throws Exception {
        mockMvc.perform(options("/api/v1/security-test")
                        .header("Origin", "http://localhost:6001")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "Authorization,Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:6001"))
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

    @Test
    void actualRequestFromAllowedOriginReceivesCorsAndExposedRequestIdHeaders() throws Exception {
        mockMvc.perform(get("/actuator/health")
                        .header("Origin", "http://localhost:6002"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:6002"))
                .andExpect(header().string(
                        "Access-Control-Expose-Headers",
                        org.hamcrest.Matchers.containsString("X-Request-Id")))
                .andExpect(header().string(
                        "Access-Control-Expose-Headers",
                        org.hamcrest.Matchers.containsString("X-Correlation-Id")))
                .andExpect(header().string("Vary", org.hamcrest.Matchers.containsString("Origin")))
                .andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));
    }

    @Test
    void actualRequestFromUnlistedOriginIsRejectedWithoutCorsHeaders() throws Exception {
        mockMvc.perform(get("/actuator/health")
                        .header("Origin", "https://evil.example"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));
    }

    @Test
    void preflightRejectsMethodsAndHeadersOutsideExplicitAllowlists() throws Exception {
        mockMvc.perform(options("/api/v1/security-test")
                        .header("Origin", "http://localhost:6002")
                        .header("Access-Control-Request-Method", "TRACE"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));

        mockMvc.perform(options("/api/v1/security-test")
                        .header("Origin", "http://localhost:6002")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "X-Internal-Secret"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void allowedPreflightAdvertisesOnlyConfiguredPolicy() throws Exception {
        mockMvc.perform(options("/api/v1/security-test")
                        .header("Origin", "http://localhost:6001")
                        .header("Access-Control-Request-Method", "PATCH")
                        .header("Access-Control-Request-Headers", "Authorization,X-Request-Id"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:6001"))
                .andExpect(header().string("Access-Control-Allow-Methods",
                        org.hamcrest.Matchers.allOf(
                                org.hamcrest.Matchers.containsString("PATCH"),
                                org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("TRACE")))))
                .andExpect(header().string("Access-Control-Max-Age", "3600"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));
    }

    private static List<Endpoint> protectedEndpoints() {
        return List.of(
                new Endpoint(HttpMethod.GET, "/api/v1/security-test"),
                new Endpoint(HttpMethod.POST, "/api/v1/security-test"),
                new Endpoint(HttpMethod.GET, "/api/v1/security/users"),
                new Endpoint(HttpMethod.POST, "/api/v1/security/users"),
                new Endpoint(HttpMethod.POST, "/api/v1/security/internal-users"),
                new Endpoint(HttpMethod.POST, "/api/v1/auth/oauth/google"),
                new Endpoint(HttpMethod.POST, "/api/v1/auth/oauth/apple"),
                new Endpoint(HttpMethod.PATCH, "/api/v1/security/users/00000000-0000-0000-0000-000000000001"),
                new Endpoint(HttpMethod.POST, "/api/v1/security/users/00000000-0000-0000-0000-000000000001/roles"),
                new Endpoint(HttpMethod.POST, "/api/v1/security/users/00000000-0000-0000-0000-000000000001/disable"),
                new Endpoint(HttpMethod.POST, "/api/v1/security/users/00000000-0000-0000-0000-000000000001/scopes"),
                new Endpoint(HttpMethod.GET, "/api/v1/security/roles"),
                new Endpoint(HttpMethod.GET, "/api/v1/security/permissions"),
                new Endpoint(HttpMethod.POST, "/api/v1/security/roles"),
                new Endpoint(HttpMethod.PATCH, "/api/v1/security/roles/00000000-0000-0000-0000-000000000001"),
                new Endpoint(HttpMethod.POST, "/api/v1/security/roles/00000000-0000-0000-0000-000000000001/activate"),
                new Endpoint(HttpMethod.POST, "/api/v1/security/roles/00000000-0000-0000-0000-000000000001/deactivate"),
                new Endpoint(HttpMethod.GET, "/api/v1/security/scopes"),
                new Endpoint(HttpMethod.GET, "/api/v1/security/scopes/00000000-0000-0000-0000-000000000201"),
                new Endpoint(HttpMethod.GET, "/api/v1/audit/events"),
                new Endpoint(HttpMethod.GET, "/api/v1/audit/events/00000000-0000-0000-0000-000000000001"),
                new Endpoint(HttpMethod.POST, "/api/v1/audit/security-events/search"),
                new Endpoint(HttpMethod.POST, "/api/v1/audit/security-events/00000000-0000-0000-0000-000000000001/resolve"),
                new Endpoint(HttpMethod.GET, "/api/v1/ikal/company"),
                new Endpoint(HttpMethod.PATCH, "/api/v1/ikal/company"),
                new Endpoint(HttpMethod.GET, "/api/v1/organization/departments"),
                new Endpoint(HttpMethod.POST, "/api/v1/organization/departments"),
                new Endpoint(HttpMethod.PATCH, "/api/v1/organization/departments/00000000-0000-0000-0000-000000000001"),
                new Endpoint(HttpMethod.POST, "/api/v1/organization/departments/00000000-0000-0000-0000-000000000001/activate"),
                new Endpoint(HttpMethod.GET, "/api/v1/organization/cost-centres"),
                new Endpoint(HttpMethod.POST, "/api/v1/organization/cost-centres"),
                new Endpoint(HttpMethod.PATCH, "/api/v1/organization/cost-centres/00000000-0000-0000-0000-000000000001"),
                new Endpoint(HttpMethod.GET, "/actuator/metrics"));
    }

    private static ResultActions assertRequiredSecurityHeaders(ResultActions response) throws Exception {
        return response
                .andExpect(header().string("Strict-Transport-Security",
                        "max-age=31536000 ; includeSubDomains ; preload"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Referrer-Policy", "no-referrer"))
                .andExpect(header().string("Content-Security-Policy",
                        "default-src 'none'; base-uri 'none'; frame-ancestors 'none'; form-action 'none'"))
                .andExpect(header().string("Permissions-Policy",
                        "camera=(), microphone=(), geolocation=(), payment=(), usb=(), browsing-topics=()"))
                .andExpect(header().string("Cross-Origin-Resource-Policy", "same-origin"))
                .andExpect(header().string("Cross-Origin-Opener-Policy", "same-origin"));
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
            SafeAuthenticationEntryPoint.class,
            AuditingAccessDeniedHandler.class,
            com.ikal.ops.common.i18n.MessageService.class,
            MfaEnforcementFilter.class,
            HealthEndpointAutoConfiguration.class,
            com.ikal.ops.common.api.RuntimeConfigController.class,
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

        @Bean
        MfaRequirementResolver mfaRequirementResolver() {
            return org.mockito.Mockito.mock(MfaRequirementResolver.class);
        }

        @Bean
        CurrentUserResolver currentUserResolver() {
            return org.mockito.Mockito.mock(CurrentUserResolver.class);
        }

        @Bean
        com.ikal.ops.audit.AuditService auditService() {
            return org.mockito.Mockito.mock(com.ikal.ops.audit.AuditService.class);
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

        @PostMapping("/api/v1/security/internal-users")
        String createInternalUser() {
            return "ok";
        }

        @GetMapping("/api/v1/customer/complaints")
        String customerComplaints() { return "ok"; }

        @PostMapping("/api/v1/customer/complaints")
        String createCustomerComplaint() { return "ok"; }

        @GetMapping("/api/v1/customer/profile")
        String customerProfile() { return "ok"; }

        @GetMapping("/api/v1/customer/orders")
        String customerOrders() { return "ok"; }

        @GetMapping("/api/v1/customer/loyalty")
        String customerLoyalty() { return "ok"; }

        @PostMapping("/api/v1/auth/customer/login")
        String customerLogin() {
            return "ok";
        }

        @PostMapping("/api/v1/auth/register")
        String register() {
            return "ok";
        }

        @PostMapping("/api/v1/auth/login")
        String login() {
            return "ok";
        }

        @PostMapping("/api/v1/auth/otp/request")
        String requestOtp() { return "ok"; }

        @PostMapping("/api/v1/auth/otp/verify")
        String verifyOtp() { return "ok"; }

        @PostMapping("/api/v1/auth/otp/whatsapp/request")
        String requestWhatsAppOtp() { return "ok"; }

        @PostMapping("/api/v1/auth/otp/whatsapp/verify")
        String verifyWhatsAppOtp() { return "ok"; }

        @PostMapping("/api/v1/auth/password-reset/request")
        String requestPasswordReset() { return "ok"; }

        @PostMapping("/api/v1/auth/password-reset/confirm")
        String confirmPasswordReset() { return "ok"; }

        @PostMapping("/api/v1/auth/refresh")
        String refreshToken() { return "ok"; }

        @PostMapping("/api/v1/auth/logout")
        String logout() { return "ok"; }

        @PostMapping("/api/v1/auth/biometric/challenge")
        String biometricChallenge() { return "ok"; }

        @PostMapping("/api/v1/auth/biometric/login")
        String biometricLogin() { return "ok"; }

        @GetMapping({
                "/api/v1/public/brands",
                "/api/v1/public/brands/{code}",
                "/api/v1/public/brands/{code}/contact",
                "/api/v1/public/brands/{code}/menu",
                "/api/v1/public/menu-items/{id}",
                "/api/v1/public/menu-items/{id}/image",
                "/api/v1/public/menu-categories/{id}/icon",
                "/catalog/v1/{brand}/images/{image}",
                "/api/v1/public/pages/{slug}",
                "/api/v1/public/legal-documents",
                "/api/v1/public/legal-documents/{type}",
                "/api/v1/public/jobs",
                "/api/v1/public/jobs/{id}"
        })
        String publicRead() { return "ok"; }

        @PostMapping({
                "/api/v1/public/contact-messages",
                "/api/v1/public/job-applications",
                "/api/v1/public/job-applications/cv/upload-request",
                "/api/v1/public/job-applications/cv/upload-request/{id}/complete"
        })
        String publicFormWrite() { return "ok"; }

        @PostMapping("/api/v1/auth/oauth/google")
        String attachGoogle() {
            return "ok";
        }

        @PostMapping("/api/v1/auth/oauth/apple")
        String attachApple() {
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

        @PostMapping("/api/v1/security/users/{userId}/disable")
        String disableUser() {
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

        @GetMapping("/api/v1/security/permissions")
        String getPermissions() {
            return "ok";
        }

        @PostMapping("/api/v1/security/roles")
        String createRole() {
            return "ok";
        }

        @PatchMapping("/api/v1/security/roles/{id}")
        String updateRole() {
            return "ok";
        }

        @PostMapping("/api/v1/security/roles/{id}/activate")
        String activateRole() {
            return "ok";
        }

        @PostMapping("/api/v1/security/roles/{id}/deactivate")
        String deactivateRole() {
            return "ok";
        }

        @GetMapping("/api/v1/security/scopes")
        String listScopes() {
            return "ok";
        }

        @GetMapping("/api/v1/security/scopes/{id}")
        String getScope() {
            return "ok";
        }

        @GetMapping("/api/v1/audit/events")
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

        @PostMapping("/api/v1/audit/security-events/{id}/resolve")
        String resolveSecurityEvent() {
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

        @GetMapping("/api/v1/organization/departments")
        String getDepartments() {
            return "ok";
        }

        @PostMapping("/api/v1/organization/departments")
        String createDepartment() {
            return "ok";
        }

        @PatchMapping("/api/v1/organization/departments/{id}")
        String updateDepartment() {
            return "ok";
        }

        @PostMapping("/api/v1/organization/departments/{id}/activate")
        String activateDepartment() {
            return "ok";
        }

        @GetMapping("/api/v1/organization/cost-centres")
        String getCostCentres() {
            return "ok";
        }

        @PostMapping("/api/v1/organization/cost-centres")
        String createCostCentre() {
            return "ok";
        }

        @PatchMapping("/api/v1/organization/cost-centres/{id}")
        String updateCostCentre() {
            return "ok";
        }

        @GetMapping("/internal/security-test")
        String internal() {
            return "forbidden";
        }
    }
}
