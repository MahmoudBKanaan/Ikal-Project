package com.ikal.ops.zatca;

import static org.assertj.core.api.Assertions.assertThat;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class TaxZatcaApiContractTest {
    @Test void exposesCanonicalTaxVatAndZatcaOperations() throws Exception {
        String tax = Files.readString(Path.of("src/main/java/com/ikal/ops/vat/api/TaxCodeController.java"));
        String vat = Files.readString(Path.of("src/main/java/com/ikal/ops/vat/api/VatReportController.java"));
        String zatca = Files.readString(Path.of("src/main/java/com/ikal/ops/zatca/api/ZatcaController.java"));
        String dev = Files.readString(Path.of("src/main/java/com/ikal/ops/zatca/api/DevZatcaSimulatorController.java"));
        assertThat(tax).contains("searchTaxCodes", "createTaxCode", "updateTaxCode");
        assertThat(vat).contains("searchVatReports", "generateVatReport", "getVatReport", "finalizeVatReport");
        assertThat(zatca).contains("searchZatcaProfiles", "updateZatcaProfile", "validateZatcaInvoice",
                "submitZatcaInvoice", "getZatcaSubmission", "retryZatcaSubmission");
        assertThat(dev).contains("@Profile({\"dev\", \"local\"})", "injectZatcaSimulatorResult",
                "Idempotency-Key");
    }
}
