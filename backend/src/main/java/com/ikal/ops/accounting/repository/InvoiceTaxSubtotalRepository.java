package com.ikal.ops.accounting.repository;

import com.ikal.ops.accounting.domain.InvoiceTaxSubtotal;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvoiceTaxSubtotalRepository extends JpaRepository<InvoiceTaxSubtotal, UUID> {
    List<InvoiceTaxSubtotal> findAllByInvoiceIdAndDeletedAtIsNullOrderByVatCategoryAsc(UUID invoiceId);
}
