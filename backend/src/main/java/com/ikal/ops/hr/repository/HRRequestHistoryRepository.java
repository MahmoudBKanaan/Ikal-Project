package com.ikal.ops.hr.repository;
import com.ikal.ops.hr.domain.HRRequestHistory; import java.util.*; import org.springframework.data.jpa.repository.JpaRepository;
public interface HRRequestHistoryRepository extends JpaRepository<HRRequestHistory,UUID>{List<HRRequestHistory> findAllByHrRequestIdAndIkalCompanyIdAndDeletedAtIsNullOrderByOccurredAtAscIdAsc(UUID requestId,UUID companyId);}
