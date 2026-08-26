package com.ikal.ops.recruitment.repository;

import com.ikal.ops.recruitment.domain.ApplicantCommunication;
import java.util.UUID;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicantCommunicationRepository extends JpaRepository<ApplicantCommunication, UUID> {
    Optional<ApplicantCommunication> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id, UUID companyId);
}
