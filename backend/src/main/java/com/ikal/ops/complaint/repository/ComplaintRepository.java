package com.ikal.ops.complaint.repository;

import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.domain.ComplaintStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ComplaintRepository extends JpaRepository<Complaint, UUID> {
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
              and (:category is null or complaint.category = :category)
              and (:status is null or complaint.status = :status)
              and (cast(:normalizedQuery as string) is null
                   or complaint.normalizedSearchText like concat('%', cast(:normalizedQuery as string), '%'))
            """)
    Page<Complaint> searchManagementComplaints(
            @Param("companyId") UUID companyId,
            @Param("brandId") UUID brandId,
            @Param("customerId") UUID customerId,
            @Param("assignedTo") UUID assignedTo,
            @Param("category") com.ikal.ops.complaint.domain.ComplaintCategory category,
            @Param("status") ComplaintStatus status,
            @Param("normalizedQuery") String normalizedQuery,
            Pageable pageable);
}
