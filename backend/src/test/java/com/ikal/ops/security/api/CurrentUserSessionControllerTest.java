package com.ikal.ops.security.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.dto.CurrentUserSessionResponse;
import com.ikal.ops.security.service.CurrentUserSessionService;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class CurrentUserSessionControllerTest {

    @Mock private CurrentUserSessionService sessionService;
    @Mock private CurrentUserResolver currentUserResolver;
    private CurrentUser actor;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        actor = new CurrentUser(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "ifm-user",
                Set.of("inventory.read"),
                Set.of(ResolvedScope.of(ScopeType.OUTLET, UUID.randomUUID())));
        lenient().when(currentUserResolver.currentUser()).thenReturn(actor);
        mvc = MockMvcBuilders.standaloneSetup(new CurrentUserSessionController(sessionService))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void returnsServerAuthoritativeCurrentSession() throws Exception {
        UUID outletId = actor.scopes().iterator().next().resourceId();
        CurrentUserSessionResponse session = new CurrentUserSessionResponse(
                actor.userId(),
                actor.ikalCompanyId(),
                "Ikal",
                "إيكال",
                UserType.INTERNAL,
                UserStatus.ACTIVE,
                true,
                false,
                actor.permissions(),
                Set.of(new ResolvedScope(
                        ScopeType.OUTLET, outletId, "Luqma Branch", "فرع لقمة")));
        when(sessionService.load(actor)).thenReturn(session);

        mvc.perform(get("/api/v1/auth/session"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.userId").value(actor.userId().toString()))
                .andExpect(jsonPath("$.data.ikalCompanyId").value(actor.ikalCompanyId().toString()))
                .andExpect(jsonPath("$.data.ikalCompanyNameEn").value("Ikal"))
                .andExpect(jsonPath("$.data.ikalCompanyNameAr").value("إيكال"))
                .andExpect(jsonPath("$.data.userType").value("INTERNAL"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.mfaEnabled").value(true))
                .andExpect(jsonPath("$.data.devControlsAvailable").value(false))
                .andExpect(jsonPath("$.data.effectivePermissions[0]").value("inventory.read"))
                .andExpect(jsonPath("$.data.resolvedScopes[0].type").value("OUTLET"))
                .andExpect(jsonPath("$.data.resolvedScopes[0].resourceId").value(outletId.toString()))
                .andExpect(jsonPath("$.data.resolvedScopes[0].nameEn").value("Luqma Branch"))
                .andExpect(jsonPath("$.data.resolvedScopes[0].nameAr").value("فرع لقمة"));

        verify(sessionService).load(actor);
    }

    @Test
    void logoutInvalidatesOnlyTheCurrentBrowserSession() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mvc.perform(post("/api/v1/auth/session/logout").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.loggedOut").value(true));

        org.junit.jupiter.api.Assertions.assertTrue(session.isInvalid());
    }
}
