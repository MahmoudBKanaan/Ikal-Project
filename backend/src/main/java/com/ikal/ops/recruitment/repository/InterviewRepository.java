package com.ikal.ops.recruitment.repository;

import com.ikal.ops.recruitment.domain.Interview;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InterviewRepository extends JpaRepository<Interview, UUID> {
  List<Interview> findAllByApplicationIdAndIkalCompanyIdAndDeletedAtIsNullOrderByScheduledAtAsc(
      UUID applicationId, UUID companyId);

  Optional<Interview> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id, UUID companyId);

  List<Interview> findAllByApplicationIdInAndIkalCompanyIdAndDeletedAtIsNull(
      java.util.Collection<UUID> applicationIds, UUID companyId);
}
