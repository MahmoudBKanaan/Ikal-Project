package com.ikal.ops.zatca.repository;

import com.ikal.ops.zatca.domain.ZatcaProfile;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ZatcaProfileRepository extends JpaRepository<ZatcaProfile, UUID> {
    Optional<ZatcaProfile> findByLegalEntityIdAndDeletedAtIsNull(UUID legalEntityId);

    List<ZatcaProfile> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByUpdatedAtDesc(UUID companyId);

    Optional<ZatcaProfile> findByIdAndDeletedAtIsNull(UUID id);
}
