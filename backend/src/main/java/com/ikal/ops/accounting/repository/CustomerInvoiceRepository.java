package com.ikal.ops.accounting.repository;

import com.ikal.ops.accounting.domain.CustomerInvoice;
import com.ikal.ops.accounting.domain.InvoiceType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerInvoiceRepository extends JpaRepository<CustomerInvoice, UUID> {
    Optional<CustomerInvoice> findByOrderIdAndInvoiceTypeAndDeletedAtIsNull(
            UUID orderId, InvoiceType invoiceType);

    Optional<CustomerInvoice> findByIdAndDeletedAtIsNull(UUID id);

    @Query("""
            select invoice from CustomerInvoice invoice
            where invoice.ikalCompanyId = :companyId
              and invoice.deletedAt is null
              and (:legalEntityId is null or invoice.legalEntityId = :legalEntityId)
            order by invoice.issuedAt desc
            """)
    List<CustomerInvoice> search(
            @Param("companyId") UUID companyId, @Param("legalEntityId") UUID legalEntityId);

    Optional<CustomerInvoice> findFirstByLegalEntityIdAndDeletedAtIsNullOrderByInvoiceCounterValueDesc(
            UUID legalEntityId);
}
