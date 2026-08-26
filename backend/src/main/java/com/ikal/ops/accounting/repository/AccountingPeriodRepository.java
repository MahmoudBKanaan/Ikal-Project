package com.ikal.ops.accounting.repository;

import com.ikal.ops.accounting.domain.AccountingPeriod;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountingPeriodRepository extends JpaRepository<AccountingPeriod, UUID> {
    Optional<AccountingPeriod> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id, UUID company);
    List<AccountingPeriod> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByStartDateDesc(UUID company);
    boolean existsByLegalEntityIdAndCodeAndDeletedAtIsNull(UUID legal, String code);
    @Query("select p from AccountingPeriod p where p.ikalCompanyId=:company and p.legalEntityId=:legal and p.deletedAt is null and p.startDate<=:date and p.endDate>=:date order by p.startDate desc")
    List<AccountingPeriod> findCovering(@Param("company") UUID company,@Param("legal") UUID legal,@Param("date") LocalDate date);

    @Query("select count(p) > 0 from AccountingPeriod p where p.legalEntityId = :legal "
            + "and p.deletedAt is null and p.startDate <= :end and p.endDate >= :start")
    boolean overlaps(@Param("legal") UUID legal, @Param("start") LocalDate start, @Param("end") LocalDate end);
}
