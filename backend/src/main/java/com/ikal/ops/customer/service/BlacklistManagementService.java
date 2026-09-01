package com.ikal.ops.customer.service;

import com.ikal.ops.customer.domain.BlacklistOrderContext;
import com.ikal.ops.customer.domain.BlacklistRecord;
import com.ikal.ops.customer.domain.BlacklistStatus;
import com.ikal.ops.customer.dto.BlacklistWriteRequest;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.ScopeType;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface BlacklistManagementService {
    BlacklistRecord create(BlacklistWriteRequest request, CurrentUser user);

    BlacklistRecord updateDraft(UUID recordId, BlacklistWriteRequest request, CurrentUser user);

    BlacklistRecord activate(UUID recordId, String reason, CurrentUser user);

    BlacklistRecord expire(UUID recordId, String reason, CurrentUser user);

    BlacklistRecord restore(UUID recordId, String reason, CurrentUser user);

    BlacklistRecord get(UUID recordId, CurrentUser user);

    List<BlacklistRecord> search(
            CurrentUser user,
            UUID customerId,
            ScopeType scopeType,
            UUID scopeId,
            BlacklistStatus status);

    Map<UUID, BlacklistCustomerIdentity> customerIdentities(
            Collection<UUID> customerIds, CurrentUser user);

    Map<UUID, String> userEmails(Collection<UUID> userIds, CurrentUser user);

    List<BlacklistRecord> list(UUID customerId, CurrentUser user);

    void requireEligibleToOrder(UUID customerId, BlacklistOrderContext context, CurrentUser user);
}
