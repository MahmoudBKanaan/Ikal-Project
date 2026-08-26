package com.ikal.ops.zatca.xml;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.accounting.domain.CustomerInvoice;
import com.ikal.ops.accounting.domain.CustomerInvoiceLine;
import com.ikal.ops.accounting.domain.InvoiceTaxSubtotal;
import com.ikal.ops.accounting.domain.InvoiceType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;

@Tag("unit")
class UblInvoiceValidatorTest {
    @Test
    void acceptsANamespaceCorrectSimplifiedInvoice() {
        CustomerInvoice invoice = invoice();
        CustomerInvoiceLine line = new CustomerInvoiceLine(
                invoice.getId() == null ? UUID.randomUUID() : invoice.getId(),
                UUID.randomUUID(), 1, "برجر", "Burger", new BigDecimal("1.000"), "PCE",
                new BigDecimal("10.0000"), new BigDecimal("10.0000"), BigDecimal.ZERO.setScale(4),
                new BigDecimal("10.0000"), "S", new BigDecimal("0.150000"),
                new BigDecimal("1.5000"), new BigDecimal("11.5000"), BigDecimal.ZERO.setScale(4));
        InvoiceTaxSubtotal tax = new InvoiceTaxSubtotal(
                UUID.randomUUID(), "S", new BigDecimal("0.150000"),
                new BigDecimal("10.0000"), new BigDecimal("1.5000"), null, null);
        Document document = UblInvoiceDocument.build(invoice, List.of(line), List.of(tax), null, null, null);
        assertThat(document.getDocumentElement().getNamespaceURI()).isEqualTo(UblInvoiceDocument.NS_INVOICE);
        assertThat(UblInvoiceValidator.validate(document).valid()).isTrue();
    }

    private static CustomerInvoice invoice() {
        CustomerInvoice invoice = new CustomerInvoice(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), null, UUID.randomUUID(),
                UUID.randomUUID(), "SIM-SINV-2026-000001", UUID.randomUUID(),
                InvoiceType.SIMPLIFIED_TAX_INVOICE, Instant.parse("2026-08-18T09:00:00Z"),
                Instant.parse("2026-08-18T08:50:00Z"), "SAR",
                new BigDecimal("10.0000"), BigDecimal.ZERO.setScale(4), BigDecimal.ZERO.setScale(4),
                BigDecimal.ZERO.setScale(4), new BigDecimal("1.5000"), new BigDecimal("11.5000"),
                BigDecimal.ZERO.setScale(4), new BigDecimal("11.5000"), "CASH", "LQ-1");
        invoice.assignSupplierSnapshot("شركة", "Company", "399999999900003", "1010000001", "CRN",
                "King Fahd Road", "1234", "5678", "Al Aziziyah", "Abha", "Asir", "61411", "SA", "0000");
        invoice.assignZatcaProfile(UUID.randomUUID(), "SIMULATION", true);
        return invoice;
    }
}
