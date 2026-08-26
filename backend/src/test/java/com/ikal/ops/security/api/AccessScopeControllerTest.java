package com.ikal.ops.security.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.ScopeType;
import com.ikal.ops.security.dto.AccessScopeResponse;
import com.ikal.ops.security.service.AccessScopeService;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@Tag("integration")
@ExtendWith(MockitoExtension.class)
class AccessScopeControllerTest {
    @Mock private AccessScopeService scopes;
    @Mock private CurrentUserResolver currentUserResolver;
    private CurrentUser actor;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        actor = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "security-admin",
                Set.of("security.scope.read"), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(actor);
        mvc = MockMvcBuilders.standaloneSetup(new AccessScopeController(scopes))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(
                        currentUserResolver))
                .build();
    }

    @Test
    void listsScopedCatalogThroughVersionedManagementEndpoint() throws Exception {
        UUID id = UUID.randomUUID();
        UUID scopeId = UUID.randomUUID();
        when(scopes.list("riyadh", actor)).thenReturn(List.of(new AccessScopeResponse(
                id, actor.ikalCompanyId(), ScopeType.OUTLET, scopeId,
                "Riyadh Outlet", "فرع الرياض")));

        mvc.perform(get("/api/v1/security/scopes").param("q", "riyadh"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(id.toString()))
                .andExpect(jsonPath("$.data[0].ikalCompanyId")
                        .value(actor.ikalCompanyId().toString()))
                .andExpect(jsonPath("$.data[0].scopeType").value("OUTLET"))
                .andExpect(jsonPath("$.data[0].scopeId").value(scopeId.toString()))
                .andExpect(jsonPath("$.data[0].nameEn").value("Riyadh Outlet"))
                .andExpect(jsonPath("$.data[0].nameAr").value("فرع الرياض"));

        verify(scopes).list("riyadh", actor);
    }

    @Test
    void endpointDeclaresRequiredReadPermission() throws Exception {
        PreAuthorize authorization = AccessScopeController.class
                .getMethod("list", String.class, CurrentUser.class)
                .getAnnotation(PreAuthorize.class);

        assertThat(authorization).isNotNull();
        assertThat(authorization.value()).isEqualTo("hasAuthority('security.scope.read')");
    }

    @Test
    void readsCanonicalScopeDetailThroughVersionedManagementEndpoint() throws Exception {
        UUID id = UUID.randomUUID();
        UUID scopeId = UUID.randomUUID();
        when(scopes.get(id, actor)).thenReturn(new AccessScopeResponse(
                id, actor.ikalCompanyId(), ScopeType.BRAND, scopeId,
                "Luqma", "لقمة"));

        mvc.perform(get("/api/v1/security/scopes/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(id.toString()))
                .andExpect(jsonPath("$.data.scopeType").value("BRAND"))
                .andExpect(jsonPath("$.data.scopeId").value(scopeId.toString()))
                .andExpect(jsonPath("$.data.nameEn").value("Luqma"));

        verify(scopes).get(id, actor);
    }

    @Test
    void detailEndpointDeclaresRequiredReadPermission() throws Exception {
        PreAuthorize authorization = AccessScopeController.class
                .getMethod("getScope", UUID.class, CurrentUser.class)
                .getAnnotation(PreAuthorize.class);

        assertThat(authorization).isNotNull();
        assertThat(authorization.value()).isEqualTo("hasAuthority('security.scope.read')");
    }
}
