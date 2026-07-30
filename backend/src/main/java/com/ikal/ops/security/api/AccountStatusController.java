package com.ikal.ops.security.api;

import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.service.AccountDisableService;
import com.ikal.ops.common.api.ApiResponse;
import jakarta.validation.Valid;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/security/users")
public class AccountStatusController {

    private final AccountDisableService accountDisableService;

    public AccountStatusController(AccountDisableService accountDisableService) {
        this.accountDisableService = Objects.requireNonNull(accountDisableService, "accountDisableService is required");
    }

    @PostMapping("/{userId}/disable")
    @PreAuthorize("hasAuthority('security.user.manage')")
    public ApiResponse<DisableUserResponse> disable(
            @PathVariable UUID userId,
            CurrentUser currentUser,
            @Valid @RequestBody DisableUserRequest request) {
        return ApiResponse.success(accountDisableService.disableUser(userId, request.reason()));
    }
}
