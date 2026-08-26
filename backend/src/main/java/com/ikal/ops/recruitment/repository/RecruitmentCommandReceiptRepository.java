package com.ikal.ops.recruitment.repository;

import com.ikal.ops.recruitment.domain.RecruitmentCommandReceipt;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecruitmentCommandReceiptRepository extends JpaRepository<RecruitmentCommandReceipt, UUID> {
    Optional<RecruitmentCommandReceipt> findByCompanyIdAndKey(UUID companyId, String key);
}
