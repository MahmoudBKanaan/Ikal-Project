package com.ikal.ops.attendance.repository;
import com.ikal.ops.attendance.domain.AttendanceShift;import java.util.*;import org.springframework.data.jpa.repository.JpaRepository;
public interface AttendanceShiftRepository extends JpaRepository<AttendanceShift,UUID>{List<AttendanceShift> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByCodeAsc(UUID companyId);Optional<AttendanceShift> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id,UUID companyId);boolean existsByIkalCompanyIdAndCodeIgnoreCaseAndDeletedAtIsNull(UUID companyId,String code);}
