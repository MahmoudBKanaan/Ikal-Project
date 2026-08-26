package com.ikal.ops.security.dto;

import com.ikal.ops.security.ScopeType;
import java.util.UUID;

/** Privacy-minimized assigned-scope projection: type and resource id only. */
public record UserAssignedScope(UUID id, ScopeType type, UUID resourceId) {}
