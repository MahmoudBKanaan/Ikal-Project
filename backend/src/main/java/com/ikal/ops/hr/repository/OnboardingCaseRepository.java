package com.ikal.ops.hr.repository;

import com.ikal.ops.hr.domain.OnboardingCase;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OnboardingCaseRepository extends JpaRepository<OnboardingCase, UUID> {
    List<OnboardingCase> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(
            UUID companyId);

    List<OnboardingCase>
            findAllByIkalCompanyIdAndEmployeeIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                    UUID companyId, UUID employeeId);

    Optional<OnboardingCase> findByIdAndIkalCompanyIdAndDeletedAtIsNull(
            UUID id, UUID companyId);
}
