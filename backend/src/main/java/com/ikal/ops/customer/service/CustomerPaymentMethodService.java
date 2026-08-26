package com.ikal.ops.customer.service;

import com.ikal.ops.customer.domain.CustomerPaymentMethod;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.UUID;

public interface CustomerPaymentMethodService {
    List<CustomerPaymentMethod> list(CurrentUser user);
    CustomerPaymentMethod makeDefault(UUID paymentMethodId, CurrentUser user);
    void delete(UUID paymentMethodId, CurrentUser user);
}
