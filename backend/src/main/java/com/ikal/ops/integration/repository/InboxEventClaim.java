package com.ikal.ops.integration.repository;

import com.ikal.ops.integration.domain.InboxStatus;
import java.util.UUID;

public record InboxEventClaim(UUID id, String payloadHash, InboxStatus status) { }
