package com.ikal.ops.accounting.pdf;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ikal.ops.accounting.domain.CustomerInvoice;
import com.ikal.ops.accounting.domain.CustomerInvoiceLine;
import com.ikal.ops.accounting.domain.InvoiceType;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.zatca.qr.ZatcaTlvQr;
import java.math.BigDecimal;
import java.time.Instant;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class SimplifiedTaxInvoicePdfRendererTest {
    @Test
    void rendersCompleteEnglishAndArabicReceiptsWithAsciiDigits() throws Exception {
        CustomerInvoice invoice = new CustomerInvoice(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), null, UUID.randomUUID(),
                UUID.randomUUID(), "SIM-SINV-2026-000002", UUID.randomUUID(),
                InvoiceType.SIMPLIFIED_TAX_INVOICE, Instant.parse("2026-08-18T09:00:00Z"),
                Instant.parse("2026-08-18T08:50:00Z"), "SAR",
                new BigDecimal("10.0000"), BigDecimal.ZERO.setScale(4), BigDecimal.ZERO.setScale(4),
                BigDecimal.ZERO.setScale(4), new BigDecimal("1.5000"), new BigDecimal("11.5000"),
                BigDecimal.ZERO.setScale(4), new BigDecimal("11.5000"), "CASH", "LQ-2");
        invoice.assignSupplierSnapshot("شركة التطوير", "Development Company", "399999999900003",
                "DEV-CR-LUQMA", "CRN", "King Fahd Road", "1234", "5678", "Al Aziziyah",
                "Abha", "Asir", "61411", "SA", "0000");
        invoice.assignCustomerSnapshot("Ahmad Al-Ghamdi", null);
        Map<Integer, String> tags = new LinkedHashMap<>();
        tags.put(ZatcaTlvQr.SELLER_NAME, "شركة التطوير");
        tags.put(ZatcaTlvQr.VAT_NUMBER, "399999999900003");
        tags.put(ZatcaTlvQr.TIMESTAMP, invoice.getIssuedAt().toString());
        tags.put(ZatcaTlvQr.TOTAL_WITH_VAT, "11.5000");
        tags.put(ZatcaTlvQr.VAT_TOTAL, "1.5000");
        invoice.assignSecurity("a".repeat(64), "b".repeat(64), ZatcaTlvQr.encode(tags), 2L, null);
        invoice.assignZatcaProfile(UUID.randomUUID(), "SIMULATION", true);
        CustomerInvoiceLine line = new CustomerInvoiceLine(
                UUID.randomUUID(), UUID.randomUUID(), 1, "برجر دجاج مع اسم طويل جداً للاختبار",
                "Chicken burger with a very long English description for wrapping",
                new BigDecimal("1.000"), "PCE", new BigDecimal("10.0000"), new BigDecimal("10.0000"),
                BigDecimal.ZERO.setScale(4), new BigDecimal("10.0000"), "S", new BigDecimal("0.150000"),
                new BigDecimal("1.5000"), new BigDecimal("11.5000"), BigDecimal.ZERO.setScale(4));
        Brand brand = mock(Brand.class);
        when(brand.getBrandCode()).thenReturn("LUQMA");
        when(brand.getNameAr()).thenReturn("لقمة");
        when(brand.getNameEn()).thenReturn("Luqma");
        Outlet outlet = mock(Outlet.class);
        when(outlet.getNameAr()).thenReturn("فرع أبها");
        when(outlet.getNameEn()).thenReturn("Abha Branch");
        when(outlet.getAddressAr()).thenReturn("طريق الملك فهد، أبها");
        when(outlet.getAddressEn()).thenReturn("King Fahd Road, Abha");
        var renderer = new SimplifiedTaxInvoicePdfRenderer();
        byte[] english = renderer.render(invoice, List.of(line), brand, outlet, Locale.ENGLISH);
        byte[] arabic = renderer.render(invoice, List.of(line), brand, outlet,
                Locale.forLanguageTag("ar-SA"));
        String englishText = extract(english);
        String arabicText = extract(arabic);

        String qaDirectory = System.getProperty("receipt.qa.dir");
        if (qaDirectory != null && !qaDirectory.isBlank()) {
            Path directory = Path.of(qaDirectory);
            Files.createDirectories(directory);
            Files.write(directory.resolve("receipt-en.pdf"), english);
            Files.write(directory.resolve("receipt-ar.pdf"), arabic);
        }

        assertThat(english).startsWith("%PDF".getBytes());
        assertThat(arabic).startsWith("%PDF".getBytes());
        assertThat(SimplifiedTaxInvoicePdfRenderer.isA4(english)).isTrue();
        assertThat(SimplifiedTaxInvoicePdfRenderer.isA4(arabic)).isTrue();
        assertThat(pageCount(english)).isEqualTo(1);
        assertThat(pageCount(arabic)).isEqualTo(1);
        assertThat(embeddedImageCount(english)).as("English logo and QR code").isGreaterThanOrEqualTo(2);
        assertThat(embeddedImageCount(arabic)).as("Arabic logo and QR code").isGreaterThanOrEqualTo(2);
        assertThat(SimplifiedTaxInvoicePdfRenderer.headerAssetOrder(false))
                .as("English header places the logo on the left and QR on the right")
                .containsExactly(SimplifiedTaxInvoicePdfRenderer.HeaderAsset.LOGO,
                        SimplifiedTaxInvoicePdfRenderer.HeaderAsset.QR);
        assertThat(SimplifiedTaxInvoicePdfRenderer.headerAssetOrder(true))
                .as("Arabic header places the QR on the left and logo on the right")
                .containsExactly(SimplifiedTaxInvoicePdfRenderer.HeaderAsset.QR,
                        SimplifiedTaxInvoicePdfRenderer.HeaderAsset.LOGO);

        var englishLabels = SimplifiedTaxInvoicePdfRenderer.ReceiptText.forLocale(Locale.ENGLISH);
        assertThat(englishLabels.arabic()).isFalse();
        assertThat(englishLabels.runDirection())
                .isEqualTo(com.lowagie.text.pdf.PdfWriter.RUN_DIRECTION_LTR);

        assertThat(englishText).contains("Simplified Tax Invoice", "Invoice number",
                "Invoice UUID", "Order number", "Issue date", "Seller", "VAT number",
                "Commercial registration number", "National address", "Customer",
                "Payment method", "Chicken burger", "Quantity", "Unit price",
                "Line discount", "Taxable amount", "VAT rate", "VAT amount",
                "Items subtotal", "Order discount", "Delivery fee", "Tax-exclusive total",
                "Grand total", "Amount due", "Invoice QR code", "Page 1",
                "Luqma", "Abha Branch", "King Fahd Road, Abha",
                "2026-000002", "399999999900003", "11.50");
        assertThat(englishText).doesNotContain("فاتورة ضريبية مبسطة", "برجر دجاج",
                "لقمة", "فرع أبها");

        var arabicLabels = SimplifiedTaxInvoicePdfRenderer.ReceiptText.forLocale(
                Locale.forLanguageTag("ar-SA"));
        assertThat(arabicLabels.arabic()).isTrue();
        assertThat(arabicLabels.runDirection())
                .isEqualTo(com.lowagie.text.pdf.PdfWriter.RUN_DIRECTION_RTL);
        assertThat(SimplifiedTaxInvoicePdfRenderer.horizontalAlignment(true, true))
                .as("OpenPDF mirrors shaped RTL text, so physical right uses ALIGN_LEFT")
                .isEqualTo(com.lowagie.text.Element.ALIGN_LEFT);
        assertThat(SimplifiedTaxInvoicePdfRenderer.horizontalAlignment(false, true))
                .as("ASCII values in Arabic cells remain LTR but are physically right-aligned")
                .isEqualTo(com.lowagie.text.Element.ALIGN_RIGHT);
        assertThat(SimplifiedTaxInvoicePdfRenderer.horizontalAlignment(false, false))
                .as("English receipt cells remain left-aligned")
                .isEqualTo(com.lowagie.text.Element.ALIGN_LEFT);
        assertThat(List.of(arabicLabels.title(), arabicLabels.invoiceNumber(),
                arabicLabels.invoiceUuid(), arabicLabels.orderNumber(), arabicLabels.issueDate(),
                arabicLabels.seller(), arabicLabels.vatNumber(), arabicLabels.crNumber(),
                arabicLabels.nationalAddress(), arabicLabels.customer(),
                arabicLabels.paymentMethod(), arabicLabels.itemsSubtotal(),
                arabicLabels.orderDiscount(), arabicLabels.delivery(),
                arabicLabels.taxExclusiveTotal(), arabicLabels.grandTotal(),
                arabicLabels.amountDue(), arabicLabels.qrLabel(), arabicLabels.page()))
                .allMatch(value -> value.matches(".*[\\u0600-\\u06FF].*"));
        assertThat(arabicLabels.lineHeaders())
                .allMatch(value -> value.matches(".*[\\u0600-\\u06FF].*"));
        assertThat(arabicText).contains("2026-000002", "399999999900003", "11.50");
        assertThat(arabicText.codePoints()
                .filter(character -> character >= 0x0600 && character <= 0x06ff).count())
                .isGreaterThan(100);
        assertThat(arabicText).doesNotContain("Simplified Tax Invoice", "Chicken burger",
                "Invoice number", "Payment method", "SIMULATION - NOT FOR TAX USE",
                "Luqma", "Abha Branch");
        assertThat(englishText).doesNotContainPattern("[٠-٩۰-۹]");
        assertThat(arabicText).doesNotContainPattern("[٠-٩۰-۹]");

    }

    private static String extract(byte[] pdf) throws Exception {
        com.lowagie.text.pdf.PdfReader reader = new com.lowagie.text.pdf.PdfReader(pdf);
        try {
            return Normalizer.normalize(
                    new com.lowagie.text.pdf.parser.PdfTextExtractor(reader).getTextFromPage(1),
                    Normalizer.Form.NFKC).replaceAll("\\s+", " ").trim();
        } finally {
            reader.close();
        }
    }

    private static int pageCount(byte[] pdf) throws Exception {
        com.lowagie.text.pdf.PdfReader reader = new com.lowagie.text.pdf.PdfReader(pdf);
        try {
            return reader.getNumberOfPages();
        } finally {
            reader.close();
        }
    }

    private static int embeddedImageCount(byte[] pdf) throws Exception {
        com.lowagie.text.pdf.PdfReader reader = new com.lowagie.text.pdf.PdfReader(pdf);
        try {
            var resources = reader.getPageN(1).getAsDict(com.lowagie.text.pdf.PdfName.RESOURCES);
            var objects = resources.getAsDict(com.lowagie.text.pdf.PdfName.XOBJECT);
            if (objects == null) return 0;
            int images = 0;
            for (var key : objects.getKeys()) {
                var object = objects.getDirectObject(key);
                if (object instanceof com.lowagie.text.pdf.PdfStream stream
                        && com.lowagie.text.pdf.PdfName.IMAGE.equals(
                                stream.getAsName(com.lowagie.text.pdf.PdfName.SUBTYPE))) {
                    images += 1;
                }
            }
            return images;
        } finally {
            reader.close();
        }
    }
}
