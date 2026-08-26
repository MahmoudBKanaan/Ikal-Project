package com.ikal.ops.customer.repository;

import com.ikal.ops.customer.domain.Customer;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {
    Optional<Customer> findByAppUserId(UUID appUserId);

    Optional<Customer> findByIdAndDeletedAtIsNull(UUID id);

    Optional<Customer> findByAppUserIdAndDeletedAtIsNull(UUID appUserId);

    List<Customer> findAllByIdInAndDeletedAtIsNull(Collection<UUID> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Customer c where c.appUserId = :appUserId and c.deletedAt is null")
    Optional<Customer> findForUpdateByAppUserId(@Param("appUserId") UUID appUserId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Customer c where c.id = :id and c.deletedAt is null")
    Optional<Customer> findForUpdateById(@Param("id") UUID id);

    List<Customer> findAllByNormalizedPhoneSearchTextAndDeletedAtIsNullOrderByCreatedAtDesc(
            String normalizedPhone);

    List<Customer> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtAscIdAsc(
            UUID ikalCompanyId);

    @Query("""
            select c from Customer c
            where c.ikalCompanyId = :companyId
              and c.deletedAt is null
              and (:status is null or c.status = :status)
              and (cast(:normalizedTextQuery as string) is null
                   or c.normalizedSearchText like concat('%', cast(:normalizedTextQuery as string), '%')
                   or (cast(:normalizedPhoneQuery as string) is not null
                       and c.normalizedPhoneSearchText like concat('%', cast(:normalizedPhoneQuery as string), '%'))
                   or lower(c.email) like lower(concat('%', cast(:rawQuery as string), '%')))
            """)
    Page<Customer> searchManagementCustomersNormalized(
            @Param("companyId") UUID companyId,
            @Param("status") com.ikal.ops.customer.domain.CustomerStatus status,
            @Param("normalizedTextQuery") String normalizedTextQuery,
            @Param("normalizedPhoneQuery") String normalizedPhoneQuery,
            @Param("rawQuery") String rawQuery,
            Pageable pageable);
}
