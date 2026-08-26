package com.ikal.ops.accounting.repository;

import com.ikal.ops.accounting.domain.CustomerInvoiceLine;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerInvoiceLineRepository extends JpaRepository<CustomerInvoiceLine, UUID> {
    List<CustomerInvoiceLine> findAllByInvoiceIdAndDeletedAtIsNullOrderByLineNumberAsc(UUID invoiceId);
}
