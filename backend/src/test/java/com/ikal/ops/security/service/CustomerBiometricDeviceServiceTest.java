package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.BiometricDevice;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.dto.EnrollBiometricDeviceRequest;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.repository.BiometricDeviceRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CustomerBiometricDeviceServiceTest {

    private static final Instant NOW = Instant.parse("2026-08-15T12:00:00Z");
    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID COMPANY_ID = UUID.randomUUID();
    private static final UUID DEVICE_ID = UUID.randomUUID();

    @Mock private AppUserRepository userRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private BiometricDeviceRepository deviceRepository;
    @Mock private PasswordHashService passwordHashService;
    @Mock private AppUser user;
    @Mock private Customer customer;

    private CustomerBiometricDeviceService service;

    @BeforeEach
    void setUp() {
        service = new CustomerBiometricDeviceService(
                userRepository, customerRepository, deviceRepository, passwordHashService,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void enrollsAnActiveCustomerDeviceWithoutPersistingTheSecret() {
        CurrentUser currentUser = new CurrentUser(USER_ID, COMPANY_ID, "customer", Set.of(), Set.of());
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(USER_ID);
        when(user.getUserType()).thenReturn(UserType.CUSTOMER);
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(user.isDeleted()).thenReturn(false);
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(USER_ID)).thenReturn(Optional.of(customer));
        when(customer.getStatus()).thenReturn(CustomerStatus.ACTIVE);
        when(deviceRepository.findByUserIdAndDeviceIdAndRevokedAtIsNull(USER_ID, DEVICE_ID))
                .thenReturn(Optional.empty());
        when(passwordHashService.hash("device-secret-value-32-chars-min")).thenReturn("$2a$12$hashed");
        when(deviceRepository.save(any(BiometricDevice.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.enroll(currentUser, new EnrollBiometricDeviceRequest(
                DEVICE_ID, "device-secret-value-32-chars-min", "ANDROID", "Pixel"));

        ArgumentCaptor<BiometricDevice> captor = ArgumentCaptor.forClass(BiometricDevice.class);
        verify(deviceRepository).save(captor.capture());
        assertThat(captor.getValue().getCredentialHash()).isEqualTo("$2a$12$hashed");
        assertThat(response.enrolled()).isTrue();
        assertThat(response.deviceId()).isEqualTo(DEVICE_ID);
        assertThat(response.platform()).isEqualTo("ANDROID");
    }

    @Test
    void concealsEnrollmentForNonCustomers() {
        CurrentUser currentUser = new CurrentUser(USER_ID, COMPANY_ID, "internal", Set.of(), Set.of());
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(user.getUserType()).thenReturn(UserType.INTERNAL);
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(USER_ID)).thenReturn(Optional.of(customer));

        assertThatThrownBy(() -> service.enroll(currentUser, new EnrollBiometricDeviceRequest(
                DEVICE_ID, "device-secret-value-32-chars-min", "ANDROID", "Pixel")))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
    }
}
