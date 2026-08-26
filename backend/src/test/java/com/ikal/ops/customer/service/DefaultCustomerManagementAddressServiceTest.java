package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerAddress;
import com.ikal.ops.customer.dto.ManagementCustomerAddressResponse;
import com.ikal.ops.customer.repository.CustomerAddressRepository;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.customer.repository.SaudiCityRepository;
import com.ikal.ops.customer.repository.SaudiNeighborhoodRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.policy.CustomerManagementPermissionPolicy;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultCustomerManagementAddressServiceTest {
    @Mock private CustomerRepository customerRepository;
    @Mock private CustomerAddressRepository addressRepository;
    @Mock private CustomerManagementPermissionPolicy permissionPolicy;
    @Mock private SaudiCityRepository cityRepository;
    @Mock private SaudiNeighborhoodRepository neighborhoodRepository;
    @Mock private Customer customer;

    private DefaultCustomerManagementAddressService service;
    private CurrentUser manager;
    private UUID customerId;

    @BeforeEach
    void setUp() {
        service = new DefaultCustomerManagementAddressService(
                customerRepository, addressRepository, permissionPolicy,
                cityRepository, neighborhoodRepository);
        manager = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "customer-manager",
                Set.of("customer.read"), Set.of());
        customerId = UUID.randomUUID();
    }

    @Test
    void masksAllLocationFieldsWithoutSensitiveRead() {
        CustomerAddress address = address(customerId);
        when(customerRepository.findByIdAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.of(customer));
        when(customer.getIkalCompanyId()).thenReturn(manager.ikalCompanyId());
        when(customer.getId()).thenReturn(customerId);
        when(permissionPolicy.canReadSensitive(manager)).thenReturn(false);
        when(addressRepository
                .findAllByCustomerIdAndDeletedAtIsNullOrderByDefaultAddressDescCreatedAtAsc(
                        customerId))
                .thenReturn(List.of(address));

        ManagementCustomerAddressResponse response = service.list(customerId, manager).getFirst();

        assertThat(response.city()).isEqualTo("***");
        assertThat(response.district()).isEqualTo("***");
        assertThat(response.addressLine()).isEqualTo("***");
        assertThat(response.latitude()).isNull();
        assertThat(response.longitude()).isNull();
        assertThat(response.label()).isEqualTo("Home");
        verify(permissionPolicy).requireRead(manager);
    }

    @Test
    void returnsFullAddressWithCompanyScopedSensitiveRead() {
        CustomerAddress address = address(customerId);
        when(customerRepository.findByIdAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.of(customer));
        when(customer.getIkalCompanyId()).thenReturn(manager.ikalCompanyId());
        when(customer.getId()).thenReturn(customerId);
        when(permissionPolicy.canReadSensitive(manager)).thenReturn(true);
        when(addressRepository
                .findAllByCustomerIdAndDeletedAtIsNullOrderByDefaultAddressDescCreatedAtAsc(
                        customerId))
                .thenReturn(List.of(address));

        ManagementCustomerAddressResponse response = service.list(customerId, manager).getFirst();

        assertThat(response.city()).isEqualTo("الرياض");
        assertThat(response.district()).isEqualTo("الياسمين");
        assertThat(response.addressLine()).isEqualTo("شارع أنس بن مالك");
        assertThat(response.latitude()).isEqualByComparingTo("24.713552");
    }

    @Test
    void rejectsCrossCompanyCustomerBeforeReadingAddresses() {
        when(customerRepository.findByIdAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.of(customer));
        when(customer.getIkalCompanyId()).thenReturn(UUID.randomUUID());

        assertThatThrownBy(() -> service.list(customerId, manager))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(addressRepository, never())
                .findAllByCustomerIdAndDeletedAtIsNullOrderByDefaultAddressDescCreatedAtAsc(
                        org.mockito.ArgumentMatchers.any());
    }

    private static CustomerAddress address(UUID ownerId) {
        return new CustomerAddress(ownerId, "Home", "الرياض", "الياسمين",
                "شارع أنس بن مالك", new BigDecimal("24.713552"),
                new BigDecimal("46.675296"), true);
    }
}
