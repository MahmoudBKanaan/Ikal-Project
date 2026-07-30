package com.ikal.ops.customer.service;

import com.ikal.ops.customer.domain.BlacklistRecord;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.UUID;

public interface BlacklistManagementService {
    BlacklistRecord create(UUID customerId, String reason, CurrentUser user);

    BlacklistRecord lift(UUID recordId, CurrentUser user);

    List<BlacklistRecord> list(UUID customerId, CurrentUser user);
}
