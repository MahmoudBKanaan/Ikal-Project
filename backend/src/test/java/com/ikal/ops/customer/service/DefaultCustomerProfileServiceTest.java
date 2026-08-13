package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.dto.CustomerProfileResponse;
import com.ikal.ops.customer.dto.UpdateCustomerProfileRequest;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.file.service.SignedDownloadService;
import com.ikal.ops.security.CurrentUser;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultCustomerProfileServiceTest {
    @Mock private CustomerRepository customerRepository;
    @Mock private FileAssetRepository fileAssetRepository;
    @Mock private SignedDownloadService signedDownloadService;

    private DefaultCustomerProfileService service() {
        return new DefaultCustomerProfileService(
                customerRepository, fileAssetRepository, signedDownloadService);
    }

    @Test
    void returnsSelfProfileWithoutIdentityOrSearchInternals() {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(userId, companyId, "customer", Set.of(), Set.of());
        Customer customer = new Customer(companyId, userId, "سارة العتيبي",
                "+966500000040", "customer@example.com");
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(userId))
                .thenReturn(Optional.of(customer));

        CustomerProfileResponse response =
                service().get(user);

        assertThat(response.fullName()).isEqualTo("سارة العتيبي");
        assertThat(response.phone()).isEqualTo("+966500000040");
        assertThat(response.email()).isEqualTo("customer@example.com");
        assertThat(response.status()).isEqualTo(CustomerStatus.PENDING_VERIFICATION);
        assertThat(CustomerProfileResponse.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .doesNotContain("appUserId", "ikalCompanyId", "normalizedPhoneSearchText",
                        "deletedAt", "deletedBy", "version");
    }

    @Test
    void hidesMissingOrCrossCompanyCustomerProfile() {
        UUID userId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                userId, UUID.randomUUID(), "customer", Set.of(), Set.of());
        Customer otherCompany = new Customer(
                UUID.randomUUID(), userId, "Customer", "+966500000041", null);
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(userId))
                .thenReturn(Optional.of(otherCompany));

        assertThatThrownBy(() -> service().get(user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
    }

    @Test
    void updatesArabicSelfProfileUnderLockAndRecordsActor() {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(userId, companyId, "customer", Set.of(), Set.of());
        Customer customer = new Customer(
                companyId, userId, "Old Name", "+966500000043", "old@example.com");
        when(customerRepository.findForUpdateByAppUserId(userId))
                .thenReturn(Optional.of(customer));
        when(customerRepository.save(customer)).thenReturn(customer);

        CustomerProfileResponse response = service()
                .update(new UpdateCustomerProfileRequest(
                        "  سارة العتيبي  ", " +966511111111 ", " NEW@EXAMPLE.COM "), user);

        assertThat(response.fullName()).isEqualTo("سارة العتيبي");
        assertThat(response.phone()).isEqualTo("+966511111111");
        assertThat(response.email()).isEqualTo("new@example.com");
        assertThat(customer.getUpdatedBy()).isEqualTo(userId);
        verify(customerRepository).save(customer);
    }

    @Test
    void rejectsCrossCompanyProfileUpdateWithoutSaving() {
        UUID userId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                userId, UUID.randomUUID(), "customer", Set.of(), Set.of());
        Customer otherCompany = new Customer(
                UUID.randomUUID(), userId, "Customer", "+966500000044", null);
        when(customerRepository.findForUpdateByAppUserId(userId))
                .thenReturn(Optional.of(otherCompany));

        assertThatThrownBy(() -> service().update(
                        new UpdateCustomerProfileRequest(
                                "Customer", "+966500000044", null), user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(customerRepository, org.mockito.Mockito.never()).save(org.mockito.ArgumentMatchers.any());
    }
}
