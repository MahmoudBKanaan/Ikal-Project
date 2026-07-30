package com.ikal.ops.platformorder.service;

import com.ikal.ops.platformorder.dto.ExternalOrderCommand;
import com.ikal.ops.platformorder.dto.PlatformPayloadIngestionResult;

public interface PlatformPayloadIngestionService {
    PlatformPayloadIngestionResult ingest(ExternalOrderCommand command);
}
