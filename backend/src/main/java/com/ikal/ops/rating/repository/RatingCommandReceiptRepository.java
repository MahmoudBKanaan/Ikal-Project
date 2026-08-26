package com.ikal.ops.rating.repository;

import com.ikal.ops.rating.domain.RatingCommandReceipt;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RatingCommandReceiptRepository extends JpaRepository<RatingCommandReceipt, UUID> {
    Optional<RatingCommandReceipt> findByCompanyIdAndKey(UUID companyId, String key);
}
