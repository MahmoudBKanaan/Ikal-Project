package com.ikal.ops.security.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.dto.CurrentUserSessionResponse;
import com.ikal.ops.security.dto.RevokeSessionsResponse;
import com.ikal.ops.security.service.CurrentUserSessionService;
import com.ikal.ops.security.service.SessionRevocationService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Objects;
import java.util.Map;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth/session")
public class CurrentUserSessionController {

    private final CurrentUserSessionService sessionService;
    private final SessionRevocationService revocationService;

    @org.springframework.beans.factory.annotation.Autowired
    public CurrentUserSessionController(
            CurrentUserSessionService sessionService,
            SessionRevocationService revocationService) {
        this.sessionService = Objects.requireNonNull(sessionService, "sessionService is required");
        this.revocationService = Objects.requireNonNull(revocationService, "revocationService is required");
    }

    CurrentUserSessionController(CurrentUserSessionService sessionService) {
        this.sessionService = Objects.requireNonNull(sessionService, "sessionService is required");
        this.revocationService = null;
    }

    @GetMapping
    public ApiResponse<CurrentUserSessionResponse> current(
            CurrentUser currentUser, HttpServletRequest request) {
        // Resolve the deferred token so CookieCsrfTokenRepository writes XSRF-TOKEN.
        // The SPA returns it as X-XSRF-TOKEN for every state-changing request.
        Object csrfAttribute = request.getAttribute(CsrfToken.class.getName());
        if (csrfAttribute instanceof CsrfToken csrfToken) csrfToken.getToken();
        return ApiResponse.success(sessionService.load(currentUser));
    }

    /**
     * Revokes every refresh-token family owned by the current user and invalidates the
     * current server-side browser session, when that local/development mechanism is enabled.
     */
    @PostMapping("/revoke-all")
    public ApiResponse<RevokeSessionsResponse> revokeAll(
            CurrentUser currentUser, HttpServletRequest request) {
        if (revocationService == null) {
            throw new IllegalStateException("Session revocation service is unavailable");
        }
        RevokeSessionsResponse response = revocationService.revokeAll(currentUser.userId());
        var session = request.getSession(false);
        if (session != null) session.invalidate();
        return ApiResponse.success(response);
    }

    /** Ends only the current browser session. */
    @PostMapping("/logout")
    public ApiResponse<Map<String, Boolean>> logout(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session != null) session.invalidate();
        return ApiResponse.success(Map.of("loggedOut", true));
    }
}
