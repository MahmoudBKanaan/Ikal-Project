package com.ikal.ops.customer.service;

import com.ikal.ops.customer.domain.ConsentType;
import com.ikal.ops.customer.domain.CustomerConsent;
import com.ikal.ops.customer.domain.CustomerConsentHistory;
import com.ikal.ops.security.CurrentUser;
import java.util.List;

public interface CustomerConsentService {
    CustomerConsent grant(ConsentType type, String source, CurrentUser user);

    CustomerConsent withdraw(ConsentType type, String source, CurrentUser user);

    List<CustomerConsentHistory> history(CurrentUser user);
}
