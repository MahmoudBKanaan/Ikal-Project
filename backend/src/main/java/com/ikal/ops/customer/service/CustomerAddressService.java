package com.ikal.ops.customer.service;

import com.ikal.ops.customer.domain.CustomerAddress;
import com.ikal.ops.customer.dto.CreateCustomerAddressCommand;
import com.ikal.ops.customer.dto.UpdateCustomerAddressCommand;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.UUID;

/** Authenticated customer self-service boundary for address management. */
public interface CustomerAddressService {
    List<CustomerAddress> list(CurrentUser user);

    CustomerAddress create(CreateCustomerAddressCommand command, CurrentUser user);

    CustomerAddress update(UUID addressId, UpdateCustomerAddressCommand command, CurrentUser user);

    CustomerAddress makeDefault(UUID addressId, CurrentUser user);

    void delete(UUID addressId, CurrentUser user);
}
