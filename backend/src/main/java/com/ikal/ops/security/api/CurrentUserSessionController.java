package com.ikal.ops.security.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.dto.CurrentUserSessionResponse;
import com.ikal.ops.security.service.CurrentUserSessionService;
import java.util.Objects;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth/session")
public class CurrentUserSessionController {

    private final CurrentUserSessionService sessionService;

    public CurrentUserSessionController(CurrentUserSessionService sessionService) {
        this.sessionService = Objects.requireNonNull(sessionService, "sessionService is required");
    }

    @GetMapping
    public ApiResponse<CurrentUserSessionResponse> current(CurrentUser currentUser) {
        return ApiResponse.success(sessionService.load(currentUser));
    }
}

