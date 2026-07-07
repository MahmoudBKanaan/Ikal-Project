package com.ikal.ops.security;

import java.util.UUID;

public record Scope(
        ScopeType type,
        UUID resourceId
) {
}

