package com.ikal.ops.security;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
                "ikal.security.require-https=true",
                "server.forward-headers-strategy=framework",
                "spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:18080/realms/ikal-test",
                "ikal.cors.allowed-origins=https://app.example.com",
                "management.health.redis.enabled=false",
                "management.health.mail.enabled=false"
        })
@AutoConfigureMockMvc
class ProductionHttpsSecurityWebTest {

    @Autowired private MockMvc mockMvc;

    @Test
    void redirectsPlainHttpRequestsToHttps() throws Exception {
        mockMvc.perform(get("/actuator/health").secure(false))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", startsWith("https://")));
    }

    @Test
    void acceptsDirectHttpsRequests() throws Exception {
        mockMvc.perform(get("/actuator/health").secure(true))
                .andExpect(status().isOk())
                .andExpect(header().string("Strict-Transport-Security",
                        "max-age=31536000 ; includeSubDomains ; preload"));
    }

    @Test
    void recognizesHttpsForwardedByProductionTlsTerminatingProxy() throws Exception {
        mockMvc.perform(get("/actuator/health")
                        .secure(false)
                        .header("Forwarded", "proto=https;host=api.ikal.sa"))
                .andExpect(status().isOk())
                .andExpect(header().string("Strict-Transport-Security",
                        "max-age=31536000 ; includeSubDomains ; preload"));
    }
}
