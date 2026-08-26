package com.ikal.ops.customer.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerAddress;
import com.ikal.ops.customer.dto.CanonicalLocation;
import com.ikal.ops.customer.dto.CreateCustomerAddressCommand;
import com.ikal.ops.customer.dto.UpdateCustomerAddressCommand;
import com.ikal.ops.customer.repository.CustomerAddressRepository;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultCustomerAddressService implements CustomerAddressService {
    private final CustomerRepository customerRepository;
    private final CustomerAddressRepository addressRepository;
    private final LocationCatalogueService locations;

    public DefaultCustomerAddressService(
            CustomerRepository customerRepository,
            CustomerAddressRepository addressRepository) {
        this(customerRepository, addressRepository, null);
    }

    @Autowired
    public DefaultCustomerAddressService(
            CustomerRepository customerRepository,
            CustomerAddressRepository addressRepository,
            LocationCatalogueService locations) {
        this.customerRepository = Objects.requireNonNull(
                customerRepository, "customerRepository is required");
        this.addressRepository = Objects.requireNonNull(
                addressRepository, "addressRepository is required");
        this.locations = locations;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerAddress> list(CurrentUser user) {
        Customer customer = currentCustomer(user);
        return addressRepository
                .findAllByCustomerIdAndDeletedAtIsNullOrderByDefaultAddressDescCreatedAtAsc(
                        customer.getId());
    }

    @Override
    @Transactional
    public CustomerAddress create(CreateCustomerAddressCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        Customer customer = currentCustomerForUpdate(user);
        boolean firstAddress = addressRepository
                .findByCustomerIdAndDefaultAddressTrueAndDeletedAtIsNull(customer.getId())
                .isEmpty();
        CanonicalLocation location = requireLocation(command.cityId(), command.neighborhoodId());
        CustomerAddress address = new CustomerAddress(
                customer.getId(), command.label(), location.city(), location.neighborhood(),
                command.addressLine(), command.latitude(), command.longitude(), firstAddress);
        address.markCreated(user.userId());
        return addressRepository.save(address);
    }

    @Override
    @Transactional
    public CustomerAddress update(
            UUID addressId, UpdateCustomerAddressCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        Customer customer = currentCustomerForUpdate(user);
        CustomerAddress address = ownedAddress(addressId, customer.getId());
        CanonicalLocation location = requireLocation(command.cityId(), command.neighborhoodId());
        address.update(command.label(), location.city(), location.neighborhood(),
                command.addressLine(), command.latitude(), command.longitude());
        address.markUpdated(user.userId());
        return addressRepository.save(address);
    }

    @Override
    @Transactional
    public CustomerAddress makeDefault(UUID addressId, CurrentUser user) {
        Customer customer = currentCustomerForUpdate(user);
        CustomerAddress selected = ownedAddress(addressId, customer.getId());
        if (selected.isDefaultAddress()) {
            return selected;
        }
        addressRepository.findByCustomerIdAndDefaultAddressTrueAndDeletedAtIsNull(customer.getId())
                .ifPresent(previous -> {
                    previous.clearDefault();
                    previous.markUpdated(user.userId());
                    addressRepository.saveAndFlush(previous);
                });
        selected.makeDefault();
        selected.markUpdated(user.userId());
        return addressRepository.save(selected);
    }

    @Override
    @Transactional
    public void delete(UUID addressId, CurrentUser user) {
        Customer customer = currentCustomerForUpdate(user);
        CustomerAddress address = ownedAddress(addressId, customer.getId());
        boolean wasDefault = address.isDefaultAddress();
        address.markDeleted(user.userId());
        addressRepository.saveAndFlush(address);
        if (wasDefault) {
            addressRepository
                    .findAllByCustomerIdAndDeletedAtIsNullOrderByDefaultAddressDescCreatedAtAsc(
                            customer.getId())
                    .stream()
                    .findFirst()
                    .ifPresent(next -> {
                        next.makeDefault();
                        next.markUpdated(user.userId());
                        addressRepository.save(next);
                    });
        }
    }

    private CanonicalLocation requireLocation(UUID cityId, UUID neighborhoodId) {
        if (locations == null) {
            throw new IllegalStateException("location catalogue is required");
        }
        return locations.requireActivePair(cityId, neighborhoodId);
    }

    private Customer currentCustomer(CurrentUser user) {
        Objects.requireNonNull(user, "user is required");
        Customer customer = customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
        if (!customer.getIkalCompanyId().equals(user.ikalCompanyId())) {
            throw NotFoundOrAccessDeniedException.forResource("customer");
        }
        return customer;
    }

    private Customer currentCustomerForUpdate(CurrentUser user) {
        Objects.requireNonNull(user, "user is required");
        Customer customer = customerRepository.findForUpdateByAppUserId(user.userId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
        if (!customer.getIkalCompanyId().equals(user.ikalCompanyId())) {
            throw NotFoundOrAccessDeniedException.forResource("customer");
        }
        return customer;
    }

    private CustomerAddress ownedAddress(UUID addressId, UUID customerId) {
        Objects.requireNonNull(addressId, "addressId is required");
        CustomerAddress address = addressRepository.findByIdAndDeletedAtIsNull(addressId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customerAddress"));
        if (!address.belongsToCustomer(customerId)) {
            throw NotFoundOrAccessDeniedException.forResource("customerAddress");
        }
        return address;
    }
}
