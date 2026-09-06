package com.ikal.ops.complaint.repository;

import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.domain.ComplaintStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ComplaintRepository extends JpaRepository<Complaint, UUID> {
    @Query("""
            select count(complaint) from Complaint complaint
            where complaint.deletedAt is null
              and complaint.status not in (
                  com.ikal.ops.complaint.domain.ComplaintStatus.CLOSED,
                  com.ikal.ops.complaint.domain.ComplaintStatus.REJECTED)
              and complaint.brandId in (
                  select brand.id from Brand brand
                  where brand.ikalCompanyId = :companyId
                    and brand.deletedAt is null
                    and (:legalEntityId is null or brand.legalEntityId = :legalEntityId)
                    and (:brandId is null or brand.id = :brandId)
                    and (:broadAccess = true
                         or brand.legalEntityId in :allowedLegalEntityIds
                         or brand.id in :allowedBrandIds))
            """)
    long countUnresolvedForDashboard(
            @Param("companyId") UUID companyId,
            @Param("legalEntityId") UUID legalEntityId,
            @Param("brandId") UUID brandId,
            @Param("broadAccess") boolean broadAccess,
            @Param("allowedLegalEntityIds") java.util.Set<UUID> allowedLegalEntityIds,
            @Param("allowedBrandIds") java.util.Set<UUID> allowedBrandIds);

    Optional<Complaint> findByIdAndDeletedAtIsNull(UUID id);

    List<Complaint> findByCustomerIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID customerId);

    List<Complaint> findByOrderIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID orderId);

    List<Complaint> findByBrandIdAndStatusAndDeletedAtIsNullOrderByCreatedAtAsc(
            UUID brandId, ComplaintStatus status);

    List<Complaint> findByAssignedToAndStatusAndDeletedAtIsNullOrderByCreatedAtAsc(
            UUID assignedTo, ComplaintStatus status);

    @Query("""
            select complaint from Complaint complaint
            where complaint.deletedAt is null
              and complaint.brandId in (
                  select brand.id from Brand brand
                  where brand.ikalCompanyId = :companyId and brand.deletedAt is null)
              and (:brandId is null or complaint.brandId = :brandId)
              and (:customerId is null or complaint.customerId = :customerId)
              and (:assignedTo is null or complaint.assignedTo = :assignedTo)
              and complaint.category = coalesce(:category, complaint.category)
              and complaint.status = coalesce(:status, complaint.status)
              and (:operationalOnly = false or complaint.status in (
                  com.ikal.ops.complaint.domain.ComplaintStatus.OPEN,
                  com.ikal.ops.complaint.domain.ComplaintStatus.IN_REVIEW,
                  com.ikal.ops.complaint.domain.ComplaintStatus.WAITING_CUSTOMER))
              and (cast(:normalizedQuery as string) is null
                   or complaint.normalizedSearchText like concat('%', cast(:normalizedQuery as string), '%'))
              and complaint.createdAt >= :createdFrom
              and complaint.createdAt < :createdToExclusive
            """)
    Page<Complaint> searchManagementComplaints(
            @Param("companyId") UUID companyId,
            @Param("brandId") UUID brandId,
            @Param("customerId") UUID customerId,
            @Param("assignedTo") UUID assignedTo,
            @Param("category") com.ikal.ops.complaint.domain.ComplaintCategory category,
            @Param("status") ComplaintStatus status,
            @Param("operationalOnly") boolean operationalOnly,
            @Param("normalizedQuery") String normalizedQuery,
            @Param("createdFrom") Instant createdFrom,
            @Param("createdToExclusive") Instant createdToExclusive,
            Pageable pageable);
}
