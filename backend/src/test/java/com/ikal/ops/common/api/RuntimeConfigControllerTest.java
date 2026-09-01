package com.ikal.ops.common.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RuntimeConfigControllerTest {
    @Test
    void publishesCanonicalPublicPkceConfigurationWithoutAClientSecret() {
        var response = new RuntimeConfigController(
                "http://localhost:18080/realms/ikal-dev/", "ikal-management-spa", "menuList,ordersBoard")
                .getRuntimeConfig();

        assertThat(response.data().issuer()).isEqualTo("http://localhost:18080/realms/ikal-dev");
        assertThat(response.data().managementClientId()).isEqualTo("ikal-management-spa");
        assertThat(response.data().authorizationEndpoint()).endsWith("/protocol/openid-connect/auth");
        assertThat(response.data().tokenEndpoint()).endsWith("/protocol/openid-connect/token");
        assertThat(response.data().pkceMethod()).isEqualTo("S256");
        assertThat(response.data().availableModules()).containsExactly("menuList", "ordersBoard");
        assertThat(response.data().toString()).doesNotContainIgnoringCase("secret");
    }
}
