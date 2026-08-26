package com.ikal.ops.hr.repository;
import com.ikal.ops.hr.domain.HRCommandReceipt; import java.util.*; import org.springframework.data.jpa.repository.*; import org.springframework.data.repository.query.Param;
public interface HRCommandReceiptRepository extends JpaRepository<HRCommandReceipt,UUID>{@Query("select r from HRCommandReceipt r where r.companyId=:companyId and r.key=:key") Optional<HRCommandReceipt> findByCompanyIdAndKey(@Param("companyId") UUID companyId,@Param("key") String key);}
