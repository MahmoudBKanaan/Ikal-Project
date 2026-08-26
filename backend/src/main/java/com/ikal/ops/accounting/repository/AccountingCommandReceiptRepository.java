package com.ikal.ops.accounting.repository;

import com.ikal.ops.accounting.domain.AccountingCommandReceipt;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountingCommandReceiptRepository extends JpaRepository<AccountingCommandReceipt, UUID> {
    @Query("select r from AccountingCommandReceipt r where r.companyId = :company and r.key = :key")
    Optional<AccountingCommandReceipt> find(@Param("company") UUID company, @Param("key") String key);
}
