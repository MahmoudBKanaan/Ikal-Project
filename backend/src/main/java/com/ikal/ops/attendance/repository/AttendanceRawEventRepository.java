package com.ikal.ops.attendance.repository;
import com.ikal.ops.attendance.domain.AttendanceRawEvent;import java.util.*;import org.springframework.data.jpa.repository.JpaRepository;
public interface AttendanceRawEventRepository extends JpaRepository<AttendanceRawEvent,UUID>{long countByIkalCompanyIdAndEmployeeId(UUID companyId,UUID employeeId);}
