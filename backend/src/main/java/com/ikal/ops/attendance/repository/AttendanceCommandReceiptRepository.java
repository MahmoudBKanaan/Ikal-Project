package com.ikal.ops.attendance.repository;
import com.ikal.ops.attendance.domain.AttendanceCommandReceipt;import java.util.*;import org.springframework.data.jpa.repository.*;import org.springframework.data.repository.query.Param;
public interface AttendanceCommandReceiptRepository extends JpaRepository<AttendanceCommandReceipt,UUID>{@Query("select r from AttendanceCommandReceipt r where r.ikalCompanyId=:companyId and r.idempotencyKey=:key")Optional<AttendanceCommandReceipt> find(@Param("companyId")UUID companyId,@Param("key")String key);}
