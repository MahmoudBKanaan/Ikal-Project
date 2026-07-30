package com.ikal.ops.platformorder.service;

import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface RestrictedRawPayloadReadService {
    String read(UUID payloadId, CurrentUser user);
}
