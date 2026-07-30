package com.ikal.ops.integration.dto;

import com.ikal.ops.integration.domain.InboxStatus;
import java.util.UUID;

public record InboxDeduplicationResult(UUID inboxEventId, InboxStatus status, boolean duplicate) { }
