package com.ikal.ops.hr.repository;

import com.ikal.ops.hr.domain.HRRequest;
import com.ikal.ops.hr.domain.HRRequestStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HRRequestRepository extends JpaRepository<HRRequest, UUID> {
    long countByIkalCompanyIdAndStatusAndDeletedAtIsNull(
            UUID ikalCompanyId, HRRequestStatus status);

    Optional<HRRequest> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id, UUID ikalCompanyId);

    List<HRRequest> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(
            UUID ikalCompanyId);

    List<HRRequest> findAllByEmployeeIdAndIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(
            UUID employeeId, UUID ikalCompanyId);

    List<HRRequest> findAllByIkalCompanyIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc(
            UUID ikalCompanyId, HRRequestStatus status);

    @Query("""
            select request from HRRequest request
            where request.ikalCompanyId = :ikalCompanyId
              and request.deletedAt is null
              and (:employeeId is null or request.employeeId = :employeeId)
              and (:status is null or request.status = :status)
            order by request.createdAt desc
            """)
    List<HRRequest> searchAccessible(
            @Param("ikalCompanyId") UUID ikalCompanyId,
            @Param("employeeId") UUID employeeId,
            @Param("status") HRRequestStatus status);
}
