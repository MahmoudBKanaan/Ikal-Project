package com.ikal.ops.security.dto;

import com.ikal.ops.security.ResolvedScope;
import java.util.Set;
import java.util.UUID;

public record EffectiveAccessResponse(
        UUID userId, Set<String> effectivePermissions, Set<ResolvedScope> resolvedScopes) {
    public EffectiveAccessResponse {
        effectivePermissions = Set.copyOf(effectivePermissions);
        resolvedScopes = Set.copyOf(resolvedScopes);
    }
}
