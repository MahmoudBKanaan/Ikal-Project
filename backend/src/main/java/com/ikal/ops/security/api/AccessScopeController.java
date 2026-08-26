package com.ikal.ops.security.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.dto.AccessScopeResponse;
import com.ikal.ops.security.service.AccessScopeService;
import io.swagger.v3.oas.annotations.Operation;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** IFM access-scope catalog; assignment remains on the user administration resource. */
@RestController
@RequestMapping("/api/v1/security/scopes")
public class AccessScopeController {
  private final AccessScopeService scopes;

  public AccessScopeController(AccessScopeService scopes) {
    this.scopes = Objects.requireNonNull(scopes, "scopes is required");
  }

  @GetMapping
  @PreAuthorize("hasAuthority('security.scope.read')")
  @Operation(operationId = "listAccessScopes")
  public ApiResponse<List<AccessScopeResponse>> list(
      @RequestParam(required = false, name = "q") String query, CurrentUser actor) {
    return ApiResponse.success(scopes.list(query, actor));
  }

  @GetMapping("/{id}")
  @PreAuthorize("hasAuthority('security.scope.read')")
  public ApiResponse<AccessScopeResponse> getScope(@PathVariable UUID id, CurrentUser actor) {
    return ApiResponse.success(scopes.get(id, actor));
  }
}
