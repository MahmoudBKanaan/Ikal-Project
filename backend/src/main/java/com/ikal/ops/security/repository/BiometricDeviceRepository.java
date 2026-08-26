package com.ikal.ops.security.repository;

import com.ikal.ops.security.domain.BiometricDevice;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BiometricDeviceRepository extends JpaRepository<BiometricDevice, UUID> {

    Optional<BiometricDevice> findByDeviceIdAndRevokedAtIsNull(UUID deviceId);

    Optional<BiometricDevice> findByUserIdAndDeviceIdAndRevokedAtIsNull(UUID userId, UUID deviceId);

    List<BiometricDevice> findByUserIdAndRevokedAtIsNull(UUID userId);
}
