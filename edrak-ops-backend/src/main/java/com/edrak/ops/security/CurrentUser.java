package com.edrak.ops.security;

import java.util.Set;
import java.util.UUID;

public record CurrentUser(
        UUID userId,
        String subject,
        String email,
        Set<String> permissions,
        Set<Scope> scopes
) {
}

