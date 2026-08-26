package com.ikal.ops.payroll.repository;
import com.ikal.ops.payroll.domain.AdvanceRepayment;import java.math.BigDecimal;import java.util.*;import org.springframework.data.jpa.repository.*;import org.springframework.data.repository.query.Param;
public interface AdvanceRepaymentRepository extends JpaRepository<AdvanceRepayment,UUID>{
 List<AdvanceRepayment> findAllByPayrollRunIdAndIkalCompanyIdAndDeletedAtIsNull(UUID payrollRunId,UUID companyId);
 @Query("select coalesce(sum(r.amount), 0) from AdvanceRepayment r where r.advanceId=:advanceId and r.deletedAt is null and r.payrollRunId<>:excludedRunId") BigDecimal repaidExcludingRun(@Param("advanceId")UUID advanceId,@Param("excludedRunId")UUID excludedRunId);
 @Query("select coalesce(sum(r.amount), 0) from AdvanceRepayment r where r.advanceId=:advanceId and r.deletedAt is null") BigDecimal repaid(@Param("advanceId")UUID advanceId);
 @Modifying @Query("delete from AdvanceRepayment r where r.payrollRunId=:runId and r.ikalCompanyId=:companyId") void deleteAllByPayrollRunIdAndIkalCompanyId(@Param("runId")UUID runId,@Param("companyId")UUID companyId);
}
