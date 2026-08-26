package com.ikal.ops.customer.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.dto.ManagementCustomerAddressResponse;
import com.ikal.ops.customer.repository.CustomerAddressRepository;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.customer.repository.SaudiCityRepository;
import com.ikal.ops.customer.repository.SaudiNeighborhoodRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.policy.CustomerManagementPermissionPolicy;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultCustomerManagementAddressService
        implements CustomerManagementAddressService {
    private final CustomerRepository customerRepository;
    private final CustomerAddressRepository addressRepository;
    private final CustomerManagementPermissionPolicy permissionPolicy;
    private final SaudiCityRepository cities;
    private final SaudiNeighborhoodRepository neighborhoods;

    public DefaultCustomerManagementAddressService(
            CustomerRepository customerRepository,
            CustomerAddressRepository addressRepository,
            CustomerManagementPermissionPolicy permissionPolicy,
            SaudiCityRepository cities,
            SaudiNeighborhoodRepository neighborhoods) {
        this.customerRepository = Objects.requireNonNull(
                customerRepository, "customerRepository is required");
        this.addressRepository = Objects.requireNonNull(
                addressRepository, "addressRepository is required");
        this.permissionPolicy = Objects.requireNonNull(
                permissionPolicy, "permissionPolicy is required");
        this.cities = Objects.requireNonNull(cities, "cities is required");
        this.neighborhoods = Objects.requireNonNull(neighborhoods, "neighborhoods is required");
    }

    @Override
    @Transactional(readOnly = true)
    public List<ManagementCustomerAddressResponse> list(
            UUID customerId, CurrentUser user) {
        Objects.requireNonNull(customerId, "customerId is required");
        Objects.requireNonNull(user, "user is required");
        permissionPolicy.requireRead(user);
        Customer customer = customerRepository.findByIdAndDeletedAtIsNull(customerId)
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
        boolean includeSensitive = permissionPolicy.canReadSensitive(user);
        return addressRepository
                .findAllByCustomerIdAndDeletedAtIsNullOrderByDefaultAddressDescCreatedAtAsc(
                        customer.getId())
                .stream()
                .map(address -> {
                    var city = address.getCityId() == null ? null
                            : cities.findByIdAndDeletedAtIsNull(address.getCityId()).orElse(null);
                    var neighborhood = address.getNeighborhoodId() == null ? null
                            : neighborhoods.findByIdAndDeletedAtIsNull(
                                    address.getNeighborhoodId()).orElse(null);
                    return ManagementCustomerAddressResponse.from(address, includeSensitive,
                            city == null ? null : city.getNameAr(),
                            city == null ? null : city.getNameEn(),
                            neighborhood == null ? null : neighborhood.getNameAr(),
                            neighborhood == null ? null : neighborhood.getNameEn());
                })
                .toList();
    }
}
