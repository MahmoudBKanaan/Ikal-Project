package com.ikal.ops.security.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.BiometricDevice;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.dto.BiometricDeviceStatusResponse;
import com.ikal.ops.security.dto.EnrollBiometricDeviceRequest;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.repository.BiometricDeviceRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registers and revokes customer device credentials used after local fingerprint unlock. */
@Service
public class CustomerBiometricDeviceService {

    private final AppUserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final BiometricDeviceRepository deviceRepository;
    private final PasswordHashService passwordHashService;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public CustomerBiometricDeviceService(
            AppUserRepository userRepository,
            CustomerRepository customerRepository,
            BiometricDeviceRepository deviceRepository,
            PasswordHashService passwordHashService) {
        this(userRepository, customerRepository, deviceRepository, passwordHashService, Clock.systemUTC());
    }

    CustomerBiometricDeviceService(
            AppUserRepository userRepository,
            CustomerRepository customerRepository,
            BiometricDeviceRepository deviceRepository,
            PasswordHashService passwordHashService,
            Clock clock) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository is required");
        this.customerRepository = Objects.requireNonNull(customerRepository, "customerRepository is required");
        this.deviceRepository = Objects.requireNonNull(deviceRepository, "deviceRepository is required");
        this.passwordHashService = Objects.requireNonNull(passwordHashService, "passwordHashService is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Transactional
    public BiometricDeviceStatusResponse enroll(CurrentUser currentUser, EnrollBiometricDeviceRequest request) {
        Objects.requireNonNull(currentUser, "currentUser is required");
        Objects.requireNonNull(request, "request is required");
        AppUser user = requireActiveCustomer(currentUser.userId());
        Instant now = Instant.now(clock);
        String hash = passwordHashService.hash(request.secret());
        BiometricDevice device = deviceRepository
                .findByUserIdAndDeviceIdAndRevokedAtIsNull(user.getId(), request.deviceId())
                .orElse(null);
        if (device == null) {
            device = new BiometricDevice(
                    user.getId(),
                    request.deviceId(),
                    hash,
                    request.platform(),
                    request.deviceLabel(),
                    now);
        } else {
            device.replaceCredential(hash, request.platform(), request.deviceLabel());
        }
        deviceRepository.save(device);
        return new BiometricDeviceStatusResponse(
                true, device.getDeviceId(), device.getCreatedAt(), device.getPlatform());
    }

    @Transactional(readOnly = true)
    public BiometricDeviceStatusResponse status(CurrentUser currentUser, UUID deviceId) {
        Objects.requireNonNull(currentUser, "currentUser is required");
        requireActiveCustomer(currentUser.userId());
        return deviceRepository
                .findByUserIdAndDeviceIdAndRevokedAtIsNull(currentUser.userId(), deviceId)
                .map(device -> new BiometricDeviceStatusResponse(
                        true, device.getDeviceId(), device.getCreatedAt(), device.getPlatform()))
                .orElseGet(() -> new BiometricDeviceStatusResponse(false, deviceId, null, null));
    }

    @Transactional
    public BiometricDeviceStatusResponse disable(CurrentUser currentUser, UUID deviceId) {
        Objects.requireNonNull(currentUser, "currentUser is required");
        requireActiveCustomer(currentUser.userId());
        BiometricDevice device = deviceRepository
                .findByUserIdAndDeviceIdAndRevokedAtIsNull(currentUser.userId(), deviceId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("biometric-device"));
        device.revoke(Instant.now(clock), currentUser.userId(), "CUSTOMER_DISABLED");
        deviceRepository.save(device);
        return new BiometricDeviceStatusResponse(false, deviceId, null, null);
    }

    @Transactional
    public void revokeAllForUser(UUID userId, String reason) {
        Instant now = Instant.now(clock);
        List<BiometricDevice> devices = deviceRepository.findByUserIdAndRevokedAtIsNull(userId);
        devices.forEach(device -> device.revoke(now, userId, reason));
        if (!devices.isEmpty()) {
            deviceRepository.saveAll(devices);
        }
    }

    private AppUser requireActiveCustomer(UUID userId) {
        AppUser user = userRepository.findById(userId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("user"));
        Customer customer = customerRepository.findByAppUserIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
        if (user.getUserType() != UserType.CUSTOMER
                || user.getStatus() != UserStatus.ACTIVE
                || user.isDeleted()
                || customer.getStatus() != CustomerStatus.ACTIVE) {
            throw NotFoundOrAccessDeniedException.forResource("customer");
        }
        return user;
    }
}
