package com.ikal.ops.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(
        classes = SecurityConfigWebTest.TestApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "ikal.security.cookie-sessions-enabled=true",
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
class SecurityConfigCookieSessionWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void explicitBearerTokenWriteDoesNotRequireBrowserCsrfToken() throws Exception {
        mockMvc.perform(post("/api/v1/security-test")
                        .header("Authorization", "Bearer valid-token"))
                .andExpect(status().isOk());
    }

    @Test
    void cookieStyleAuthenticatedWriteStillRequiresBrowserCsrfToken() throws Exception {
        mockMvc.perform(post("/api/v1/security-test").with(user("cookie-customer")))
                .andExpect(status().isForbidden());
    }
}
