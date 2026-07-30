package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerAddress;
import com.ikal.ops.customer.dto.CreateCustomerAddressCommand;
import com.ikal.ops.customer.dto.UpdateCustomerAddressCommand;
import com.ikal.ops.customer.repository.CustomerAddressRepository;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.CurrentUser;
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
class DefaultCustomerAddressServiceTest {
    @Mock private CustomerRepository customerRepository;
    @Mock private CustomerAddressRepository addressRepository;
    @Mock private Customer customer;

    private DefaultCustomerAddressService service;
    private CurrentUser user;
    private UUID customerId;

    @BeforeEach
    void setUp() {
        service = new DefaultCustomerAddressService(customerRepository, addressRepository);
        UUID companyId = UUID.randomUUID();
        user = new CurrentUser(UUID.randomUUID(), companyId, "customer", Set.of(), Set.of());
        customerId = UUID.randomUUID();
        lenient().when(customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(customer));
        lenient().when(customerRepository.findForUpdateByAppUserId(user.userId()))
                .thenReturn(Optional.of(customer));
        lenient().when(customer.getId()).thenReturn(customerId);
        lenient().when(customer.getIkalCompanyId()).thenReturn(companyId);
    }

    @Test
    void listsOnlyCurrentCustomersActiveAddresses() {
        CustomerAddress address = address(customerId);
        when(addressRepository
                .findAllByCustomerIdAndDeletedAtIsNullOrderByDefaultAddressDescCreatedAtAsc(
                        customerId))
                .thenReturn(List.of(address));

        assertThat(service.list(user)).containsExactly(address);
    }

    @Test
    void createsAddressForServerResolvedCustomerAndRecordsActor() {
        when(addressRepository.save(any(CustomerAddress.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerAddress saved = service.create(new CreateCustomerAddressCommand(
                "المنزل", "الرياض", "الياسمين", "شارع أنس بن مالك",
                new BigDecimal("24.713552"), new BigDecimal("46.675296")), user);

        assertThat(saved.getCustomerId()).isEqualTo(customerId);
        assertThat(saved.getLabel()).isEqualTo("المنزل");
        assertThat(saved.isDefaultAddress()).isTrue();
        assertThat(saved.getCreatedBy()).isEqualTo(user.userId());
        verify(addressRepository).save(saved);
    }

    @Test
    void updatesOwnedAddressAndRecordsActor() {
        UUID addressId = UUID.randomUUID();
        CustomerAddress address = address(customerId);
        when(addressRepository.findByIdAndDeletedAtIsNull(addressId))
                .thenReturn(Optional.of(address));
        when(addressRepository.save(address)).thenReturn(address);

        CustomerAddress saved = service.update(addressId, new UpdateCustomerAddressCommand(
                "Work", "Riyadh", "Olaya", "King Fahd Road", null, null), user);

        assertThat(saved.getLabel()).isEqualTo("Work");
        assertThat(saved.getUpdatedBy()).isEqualTo(user.userId());
    }

    @Test
    void softDeletesOwnedAddress() {
        UUID addressId = UUID.randomUUID();
        CustomerAddress address = address(customerId);
        when(addressRepository.findByIdAndDeletedAtIsNull(addressId))
                .thenReturn(Optional.of(address));

        service.delete(addressId, user);

        assertThat(address.isDeleted()).isTrue();
        assertThat(address.getDeletedBy()).isEqualTo(user.userId());
        verify(addressRepository).saveAndFlush(address);
    }

    @Test
    void hidesAddressOwnedByAnotherCustomerAndDoesNotSave() {
        UUID addressId = UUID.randomUUID();
        when(addressRepository.findByIdAndDeletedAtIsNull(addressId))
                .thenReturn(Optional.of(address(UUID.randomUUID())));

        assertThatThrownBy(() -> service.update(addressId, new UpdateCustomerAddressCommand(
                        "Work", "Riyadh", "Olaya", "Road", null, null), user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(addressRepository, never()).save(any());
    }

    @Test
    void keepsLaterAddressNonDefaultWhenDefaultAlreadyExists() {
        CustomerAddress existing = address(customerId);
        existing.makeDefault();
        when(addressRepository.findByCustomerIdAndDefaultAddressTrueAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.of(existing));
        when(addressRepository.save(any(CustomerAddress.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerAddress created = service.create(new CreateCustomerAddressCommand(
                "Work", "Riyadh", "Olaya", "Road", null, null), user);

        assertThat(created.isDefaultAddress()).isFalse();
    }

    @Test
    void switchesDefaultAfterFlushingPreviousAddress() {
        UUID addressId = UUID.randomUUID();
        CustomerAddress previous = address(customerId);
        previous.makeDefault();
        CustomerAddress selected = address(customerId);
        when(addressRepository.findByIdAndDeletedAtIsNull(addressId))
                .thenReturn(Optional.of(selected));
        when(addressRepository.findByCustomerIdAndDefaultAddressTrueAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.of(previous));
        when(addressRepository.save(selected)).thenReturn(selected);

        CustomerAddress result = service.makeDefault(addressId, user);

        assertThat(previous.isDefaultAddress()).isFalse();
        assertThat(selected.isDefaultAddress()).isTrue();
        assertThat(result).isSameAs(selected);
        verify(addressRepository).saveAndFlush(previous);
        verify(addressRepository).save(selected);
    }

    @Test
    void deletingDefaultPromotesNextActiveAddress() {
        UUID addressId = UUID.randomUUID();
        CustomerAddress removed = address(customerId);
        removed.makeDefault();
        CustomerAddress next = address(customerId);
        when(addressRepository.findByIdAndDeletedAtIsNull(addressId))
                .thenReturn(Optional.of(removed));
        when(addressRepository
                .findAllByCustomerIdAndDeletedAtIsNullOrderByDefaultAddressDescCreatedAtAsc(
                        customerId))
                .thenReturn(List.of(next));

        service.delete(addressId, user);

        assertThat(removed.isDeleted()).isTrue();
        assertThat(next.isDefaultAddress()).isTrue();
        verify(addressRepository).saveAndFlush(removed);
        verify(addressRepository).save(next);
    }

    @Test
    void rejectsUserWithoutCustomerProfile() {
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.list(user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(addressRepository, never())
                .findAllByCustomerIdAndDeletedAtIsNullOrderByDefaultAddressDescCreatedAtAsc(any());
    }

    @Test
    void rejectsCrossCompanyCustomerBeforeListingAddresses() {
        when(customer.getIkalCompanyId()).thenReturn(UUID.randomUUID());

        assertThatThrownBy(() -> service.list(user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(addressRepository, never())
                .findAllByCustomerIdAndDeletedAtIsNullOrderByDefaultAddressDescCreatedAtAsc(any());
    }

    private static CustomerAddress address(UUID ownerId) {
        return new CustomerAddress(ownerId, "Home", "Riyadh", "Olaya",
                "King Fahd Road", null, null, false);
    }
}
