package com.edrak.ops.security;

import java.util.UUID;

public record Scope(
        ScopeType type,
        UUID resourceId
) {
}

