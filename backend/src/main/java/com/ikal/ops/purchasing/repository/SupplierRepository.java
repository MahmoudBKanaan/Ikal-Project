package com.ikal.ops.purchasing.repository;
import com.ikal.ops.purchasing.domain.Supplier;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SupplierRepository extends JpaRepository<Supplier,UUID>{Optional<Supplier> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id,UUID companyId);List<Supplier> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByNameEn(UUID companyId);boolean existsByIkalCompanyIdAndCodeAndDeletedAtIsNull(UUID companyId,String code);}
