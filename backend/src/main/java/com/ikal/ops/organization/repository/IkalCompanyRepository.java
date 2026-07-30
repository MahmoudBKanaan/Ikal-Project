package com.ikal.ops.organization.repository;

import com.ikal.ops.organization.domain.IkalCompany;
import com.ikal.ops.organization.domain.CompanyStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IkalCompanyRepository extends JpaRepository<IkalCompany, UUID> {

    Optional<IkalCompany> findByCode(String code);

    Optional<IkalCompany> findByCodeAndStatusAndDeletedAtIsNull(String code, CompanyStatus status);

    @Query("""
            select company
            from IkalCompany company
            where company.id = :id
              and company.deletedAt is null
            """)
    Optional<IkalCompany> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select company
            from IkalCompany company
            where company.deletedAt is null
              and (:query is null
                   or lower(company.code) like lower(concat('%', :query, '%'))
                   or lower(company.nameEn) like lower(concat('%', :query, '%'))
                   or lower(company.nameAr) like lower(concat('%', :query, '%')))
            order by company.code asc
            """)
    List<IkalCompany> searchAccessible(@Param("query") String query);
}
