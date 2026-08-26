package com.ikal.ops.vat;

import static org.assertj.core.api.Assertions.*;

import com.ikal.ops.vat.domain.TaxCode;
import com.ikal.ops.vat.domain.VatReport;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class TaxAndVatDomainTest {
    @Test void preservesExactSixDecimalTaxRateAndFourDecimalReportTotals() {
        TaxCode code = new TaxCode(UUID.randomUUID(), UUID.randomUUID(), "vat_s_15",
                new BigDecimal("0.150000"), "vat", "s", LocalDate.of(2026,1,1), null, "active");
        assertThat(code.getRate()).isEqualByComparingTo("0.150000");
        VatReport report = new VatReport(UUID.randomUUID(), UUID.randomUUID(),
                LocalDate.of(2026,1,1), LocalDate.of(2026,3,31));
        report.applyTotals(new BigDecimal("150.1234"), new BigDecimal("50.1000"), Instant.now());
        assertThat(report.getNetVat()).isEqualByComparingTo("100.0234");
        report.finalizeReport(Instant.now());
        assertThat(report.getStatus()).isEqualTo("FINALIZED");
    }

    @Test void rejectsInvalidRatesAndPeriods() {
        assertThatThrownBy(() -> new TaxCode(UUID.randomUUID(), UUID.randomUUID(), "BAD",
                new BigDecimal("1.000001"), "VAT", "S", LocalDate.now(), null, "ACTIVE"))
                .hasMessageContaining("between 0 and 1");
        assertThatThrownBy(() -> new VatReport(UUID.randomUUID(), UUID.randomUUID(),
                LocalDate.of(2026,2,1), LocalDate.of(2026,1,1)))
                .hasMessageContaining("period");
    }
}
