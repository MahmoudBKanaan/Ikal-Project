package com.ikal.ops.hr.repository;
import com.ikal.ops.hr.domain.HRRequestMessage; import java.util.*; import org.springframework.data.jpa.repository.JpaRepository;
public interface HRRequestMessageRepository extends JpaRepository<HRRequestMessage,UUID>{List<HRRequestMessage> findAllByHrRequestIdAndIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtAscIdAsc(UUID requestId,UUID companyId);Optional<HRRequestMessage> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id,UUID companyId);}
