package com.ikal.ops.mgmt.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.ikal.ops.organization.service.CompanyReadService;
import com.ikal.ops.organization.service.CompanyUpdateService;
import com.ikal.ops.security.PermissionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;

@ExtendWith(MockitoExtension.class)
class IfmSupportControllerTest {
    @Mock private CompanyReadService companyRead;
    @Mock private CompanyUpdateService companyUpdate;
    @Mock private PermissionService permissions;
    @Mock private JdbcTemplate jdbc;
    @Mock private Environment environment;

    @Test
    void reportsConfiguredAuthenticationPolicyWithoutCredentialMaterial() {
        when(environment.getActiveProfiles()).thenReturn(new String[0]);
        var response = new IfmSupportController(
                companyRead, companyUpdate, permissions, jdbc, environment,
                "https://identity.example.test/realms/ikal/", true).authPolicy();

        assertThat(response.data())
                .containsEntry("issuer", "https://identity.example.test/realms/ikal")
                .containsEntry("identityProvider", "keycloak")
                .containsEntry("mfaRequired", true);
    }
}
