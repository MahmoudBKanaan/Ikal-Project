package com.ikal.ops.accounting.pdf;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.ikal.ops.accounting.domain.CustomerInvoice;
import com.ikal.ops.accounting.domain.CustomerInvoiceLine;
import com.ikal.ops.accounting.money.InvoiceRounding;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.outlet.domain.Outlet;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Server-side A4 PDF for فاتورة ضريبية مبسطة / Simplified Tax Invoice.
 *
 * <p>Profile: PDF 1.7 with embedded TrueType Arabic font. PDF/A-3 with embedded UBL is not
 * required for simplified B2C receipts; the canonical XML is stored as a separate private
 * artifact.
 */
public class SimplifiedTaxInvoicePdfRenderer {
    private static final ZoneId RIYADH = ZoneId.of("Asia/Riyadh");
    private static final DateTimeFormatter ISSUED =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.ENGLISH).withZone(RIYADH);
    private static final Color PRIMARY_GREEN = new Color(0x08, 0x76, 0x4F);
    private static final Color ACCENT_CORAL = new Color(0xFF, 0x65, 0x54);
    private static final Color SURFACE_MINT = new Color(0xEA, 0xF2, 0xED);
    private static final Color SURFACE_CORAL = new Color(0xFF, 0xEE, 0xEA);
    private static final Color OUTLINE_GREEN = new Color(0x75, 0xA3, 0x90);

    public byte[] render(
            CustomerInvoice invoice,
            List<CustomerInvoiceLine> lines,
            Brand brand,
            Outlet outlet) {
        return render(invoice, lines, brand, outlet, Locale.ENGLISH);
    }

    public byte[] render(
            CustomerInvoice invoice,
            List<CustomerInvoiceLine> lines,
            Brand brand,
            Outlet outlet,
            Locale locale) {
        Objects.requireNonNull(invoice, "invoice is required");
        ReceiptText text = ReceiptText.forLocale(locale);
        try {
            Fonts fonts = Fonts.load(text.arabic());
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            Document document = new Document(PageSize.A4, 36, 36, 72, 54);
            PdfWriter writer = PdfWriter.getInstance(document, output);
            writer.setPageEvent(new HeaderFooter(invoice, fonts, text));
            document.open();
            PdfPTable receiptHeader = receiptHeader(invoice, brand, fonts, text);
            if (receiptHeader != null) document.add(receiptHeader);
            document.add(title(fonts, text.title(), text.arabic()));
            if (invoice.isSimulation()) {
                document.add(simulationNotice(fonts, text));
            }
            document.add(metaTable(invoice, brand, outlet, fonts, text));
            document.add(sellerTable(invoice, outlet, fonts, text));
            document.add(lineTable(invoice, lines, fonts, text));
            document.add(totalsTable(invoice, fonts, text));
            document.close();
            return output.toByteArray();
        } catch (RuntimeException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException("invoice PDF could not be generated", exception);
        }
    }

    static boolean isA4(byte[] pdf) {
        try {
            com.lowagie.text.pdf.PdfReader reader = new com.lowagie.text.pdf.PdfReader(pdf);
            com.lowagie.text.Rectangle box = reader.getPageSize(1);
            reader.close();
            return Math.abs(box.getWidth() - PageSize.A4.getWidth()) < 1
                    && Math.abs(box.getHeight() - PageSize.A4.getHeight()) < 1;
        } catch (Exception exception) {
            return false;
        }
    }

    private static PdfPTable title(Fonts fonts, String value, boolean arabic) {
        return singleCellBlock(fonts.bold(16), value, arabic, 4);
    }

    private static PdfPTable simulationNotice(Fonts fonts, ReceiptText text) {
        PdfPTable table = new PdfPTable(1);
        table.setWidthPercentage(72);
        table.setSpacingAfter(8);
        PdfPCell cell = cell(fonts.accent(9), text.simulationNotice(), text.arabic());
        cell.setBackgroundColor(SURFACE_CORAL);
        cell.setBorderColor(ACCENT_CORAL);
        cell.setPaddingTop(6);
        cell.setPaddingBottom(6);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        table.addCell(cell);
        return table;
    }

    private static PdfPTable singleCellBlock(
            Font font, String value, boolean arabic, float spacingAfter) {
        PdfPTable table = new PdfPTable(1);
        table.setWidthPercentage(100);
        table.setSpacingBefore(4);
        table.setSpacingAfter(spacingAfter);
        PdfPCell cell = cell(font, value, arabic);
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPaddingTop(6);
        cell.setPaddingBottom(6);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        table.addCell(cell);
        return table;
    }

    private static PdfPTable metaTable(
            CustomerInvoice invoice, Brand brand, Outlet outlet, Fonts fonts, ReceiptText text) {
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.setRunDirection(text.runDirection());
        table.setSpacingBefore(8);
        table.setSpacingAfter(8);
        addMeta(table, fonts, text.invoiceNumber(), invoice.getInvoiceNumber(), text.arabic());
        addMeta(table, fonts, text.invoiceUuid(), invoice.getInvoiceUuid().toString(), text.arabic());
        addMeta(table, fonts, text.orderNumber(),
                invoice.getOrderNumberSnapshot() == null ? invoice.getOrderId().toString()
                        : invoice.getOrderNumberSnapshot(), text.arabic());
        addMeta(table, fonts, text.issueDate(), ISSUED.format(invoice.getIssuedAt()), text.arabic());
        addMeta(table, fonts, text.brand(), localizedBrand(brand, text.arabic()), text.arabic());
        addMeta(table, fonts, text.outlet(), localizedOutlet(outlet, text.arabic()), text.arabic());
        addMeta(table, fonts, text.paymentMethod(),
                localizedPaymentMethod(invoice.getPaymentMethod(), text), text.arabic());
        return table;
    }

    private static PdfPTable sellerTable(
            CustomerInvoice invoice, Outlet outlet, Fonts fonts, ReceiptText text) {
        PdfPTable table = new PdfPTable(1);
        table.setWidthPercentage(100);
        table.setSpacingAfter(8);
        String address = localizedOutletAddress(outlet, text.arabic());
        if (address == null || address.isBlank()) {
            address = String.join(text.arabic() ? " ، " : ", ", java.util.stream.Stream.of(
                invoice.getSupplierBuildingNumber(),
                invoice.getSupplierStreet(),
                invoice.getSupplierAdditionalNumber(),
                invoice.getSupplierDistrict(),
                invoice.getSupplierCity(),
                invoice.getSupplierProvince(),
                invoice.getSupplierPostalCode(),
                invoice.getSupplierCountryCode())
                .filter(value -> value != null && !value.isBlank())
                .toList());
        }
        String sellerName = text.arabic()
                ? invoice.getSupplierLegalNameAr() : invoice.getSupplierLegalNameEn();
        StringBuilder details = new StringBuilder()
                .append(text.seller()).append(": ").append(sellerName).append('\n')
                .append(text.vatNumber()).append(": ").append(invoice.getSupplierVatNumber()).append('\n')
                .append(text.crNumber()).append(": ")
                .append(dash(invoice.getSupplierCrNumber())).append('\n')
                .append(text.nationalAddress()).append(": ").append(address);
        if (invoice.getCustomerName() != null && !invoice.getCustomerName().isBlank()) {
            details.append('\n').append(text.customer()).append(": ").append(invoice.getCustomerName());
        }
        if (invoice.getCustomerVatNumber() != null && !invoice.getCustomerVatNumber().isBlank()) {
            details.append('\n').append(text.customerVat()).append(": ")
                    .append(invoice.getCustomerVatNumber());
        }
        PdfPCell cell = cell(fonts.plain(9), details.toString(), text.arabic());
        cell.setBackgroundColor(SURFACE_MINT);
        table.addCell(cell);
        return table;
    }

    private static PdfPTable lineTable(
            CustomerInvoice invoice, List<CustomerInvoiceLine> lines, Fonts fonts, ReceiptText text) {
        PdfPTable table = new PdfPTable(new float[] {3.2f, 0.8f, 1.1f, 1.1f, 1.1f, 0.8f, 1.0f, 1.2f});
        table.setWidthPercentage(100);
        table.setRunDirection(text.runDirection());
        table.setHeaderRows(1);
        for (String header : text.lineHeaders()) {
            PdfPCell cell = cell(fonts.bold(7), header, text.arabic());
            cell.setBackgroundColor(PRIMARY_GREEN);
            cell.setPhrase(new Phrase(header, new Font(fonts.base, 7, Font.BOLD, Color.WHITE)));
            cell.setRunDirection(text.runDirection());
            table.addCell(cell);
        }
        if (lines != null) {
            for (CustomerInvoiceLine line : lines) {
                table.addCell(valueCell(fonts,
                        text.arabic() ? line.getItemNameAr() : line.getItemNameEn(), text.arabic()));
                table.addCell(valueCell(fonts, ascii(line.getQuantity()), text.arabic()));
                table.addCell(valueCell(fonts, money(invoice, line.getUnitPriceExclusive(), text), text.arabic()));
                table.addCell(valueCell(fonts, money(invoice, line.getLineDiscount(), text), text.arabic()));
                table.addCell(valueCell(fonts, money(invoice, line.getTaxableAmount(), text), text.arabic()));
                table.addCell(valueCell(fonts, ascii(line.getVatRate().movePointRight(2)) + "%", text.arabic()));
                table.addCell(valueCell(fonts, money(invoice, line.getVatAmount(), text), text.arabic()));
                table.addCell(valueCell(fonts, money(invoice, line.getTotalInclusive(), text), text.arabic()));
            }
        }
        return table;
    }

    private static PdfPTable totalsTable(CustomerInvoice invoice, Fonts fonts, ReceiptText text) {
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(50);
        table.setRunDirection(text.runDirection());
        table.setHorizontalAlignment(Element.ALIGN_RIGHT);
        table.setSpacingBefore(10);
        addMeta(table, fonts, text.itemsSubtotal(), money(invoice,
                invoice.getTaxExclusiveTotal().subtract(invoice.getDeliveryCharge())
                        .add(invoice.getLineDiscountTotal()).add(invoice.getOrderDiscountTotal()), text), text.arabic());
        addMeta(table, fonts, text.lineDiscount(), money(invoice, invoice.getLineDiscountTotal(), text), text.arabic());
        addMeta(table, fonts, text.orderDiscount(), money(invoice, invoice.getOrderDiscountTotal(), text), text.arabic());
        addMeta(table, fonts, text.delivery(), money(invoice, invoice.getDeliveryCharge(), text), text.arabic());
        addMeta(table, fonts, text.taxExclusiveTotal(), money(invoice, invoice.getTaxExclusiveTotal(), text), text.arabic());
        addMeta(table, fonts, text.vatTotal(), money(invoice, invoice.getTaxTotal(), text), text.arabic());
        addMeta(table, fonts, text.grandTotal(), money(invoice, invoice.getTaxInclusiveTotal(), text), text.arabic());
        addMeta(table, fonts, text.prepaid(), money(invoice, invoice.getPrepaidAmount(), text), text.arabic());
        addMeta(table, fonts, text.amountDue(), money(invoice, invoice.getPayableAmount(), text), text.arabic());
        return table;
    }

    private static void addMeta(
            PdfPTable table, Fonts fonts, String label, String value, boolean arabic) {
        PdfPCell labelCell = cell(fonts.bold(8), label, arabic);
        labelCell.setBackgroundColor(SURFACE_MINT);
        table.addCell(labelCell);
        // ASCII identifiers must keep LTR shaping so UUIDs, dates, and hyphens remain intact,
        // while their cell alignment still follows the receipt locale.
        table.addCell(valueCell(fonts, value, arabic));
    }

    private static PdfPCell valueCell(Fonts fonts, String value, boolean arabicReceipt) {
        return cell(fonts.value(8, value), value,
                arabicReceipt && containsArabic(value), arabicReceipt);
    }

    private static boolean containsArabic(String value) {
        if (value == null) return false;
        return value.codePoints().anyMatch(character ->
                (character >= 0x0600 && character <= 0x06ff)
                        || (character >= 0x0750 && character <= 0x077f)
                        || (character >= 0x08a0 && character <= 0x08ff));
    }

    private static PdfPCell cell(Font font, String text, boolean arabic) {
        return cell(font, text, arabic, arabic);
    }

    private static PdfPCell cell(
            Font font, String text, boolean rightToLeft, boolean alignRight) {
        PdfPCell cell = new PdfPCell(new Phrase(text == null ? "" : text, font));
        cell.setPadding(4);
        cell.setBorderColor(OUTLINE_GREEN);
        cell.setBorderWidth(0.6f);
        cell.setRunDirection(rightToLeft ? PdfWriter.RUN_DIRECTION_RTL : PdfWriter.RUN_DIRECTION_LTR);
        // OpenPDF mirrors horizontal alignment when an RTL run direction is active.
        // ALIGN_LEFT therefore produces the physical right edge for shaped Arabic text.
        cell.setHorizontalAlignment(horizontalAlignment(rightToLeft, alignRight));
        return cell;
    }

    static int horizontalAlignment(boolean rightToLeft, boolean alignRight) {
        return alignRight && !rightToLeft ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT;
    }

    private static String money(CustomerInvoice invoice, java.math.BigDecimal amount, ReceiptText text) {
        return InvoiceRounding.presentString(amount) + " "
                + (text.arabic() && "SAR".equals(invoice.getCurrency()) ? "ر.س" : invoice.getCurrency());
    }

    private static String ascii(java.math.BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    private static String dash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private static String localizedBrand(Brand brand, boolean arabic) {
        if (brand == null) return "-";
        String primary = arabic ? brand.getNameAr() : brand.getNameEn();
        String fallback = arabic ? brand.getNameEn() : brand.getNameAr();
        return primary == null || primary.isBlank() ? dash(fallback) : primary;
    }

    private static String localizedOutlet(Outlet outlet, boolean arabic) {
        if (outlet == null) return "-";
        String primary = arabic ? outlet.getNameAr() : outlet.getNameEn();
        String fallback = arabic ? outlet.getNameEn() : outlet.getNameAr();
        return primary == null || primary.isBlank() ? dash(fallback) : primary;
    }

    private static String localizedOutletAddress(Outlet outlet, boolean arabic) {
        if (outlet == null) return null;
        String primary = arabic ? outlet.getAddressAr() : outlet.getAddressEn();
        String fallback = arabic ? outlet.getAddressEn() : outlet.getAddressAr();
        return primary == null || primary.isBlank() ? fallback : primary;
    }

    private static String localizedPaymentMethod(String method, ReceiptText text) {
        if (method == null || method.isBlank()) return "-";
        if (!text.arabic()) {
            return switch (method.toUpperCase(Locale.ROOT)) {
                case "CASH" -> "Cash";
                case "CARD" -> "Card";
                case "MADA" -> "Mada";
                case "APPLE_PAY" -> "Apple Pay";
                default -> method.replace('_', ' ');
            };
        }
        return switch (method.toUpperCase(Locale.ROOT)) {
            case "CASH" -> "نقداً";
            case "CARD" -> "بطاقة";
            case "MADA" -> "مدى";
            case "APPLE_PAY" -> "آبل باي";
            default -> "دفع إلكتروني";
        };
    }

    private static PdfPTable receiptHeader(
            CustomerInvoice invoice, Brand brand, Fonts fonts, ReceiptText text) throws Exception {
        Image logo = brandLogo(brand, text.arabic());
        Image qr = invoice.getQrPayload() == null ? null : qrImage(invoice.getQrPayload());
        if (logo == null && qr == null) return null;

        PdfPTable table = new PdfPTable(2);
        table.setRunDirection(PdfWriter.RUN_DIRECTION_LTR);
        table.setWidthPercentage(100);
        table.setSpacingAfter(5);
        for (HeaderAsset asset : headerAssetOrder(text.arabic())) {
            boolean leftCell = asset == headerAssetOrder(text.arabic()).get(0);
            Image image = asset == HeaderAsset.LOGO ? logo : qr;
            PdfPCell cell = new PdfPCell();
            cell.setBorder(Rectangle.NO_BORDER);
            cell.setFixedHeight(112);
            cell.setPadding(0);
            cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            if (image != null) {
                image.setAlignment(leftCell ? Element.ALIGN_LEFT : Element.ALIGN_RIGHT);
                cell.addElement(image);
                if (asset == HeaderAsset.QR) {
                    Paragraph label = new Paragraph(text.qrLabel(), fonts.plain(8));
                    label.setAlignment(leftCell ? Element.ALIGN_LEFT : Element.ALIGN_RIGHT);
                    label.setLeading(9);
                    cell.addElement(label);
                }
            }
            table.addCell(cell);
        }
        return table;
    }

    static List<HeaderAsset> headerAssetOrder(boolean arabic) {
        return arabic
                ? List.of(HeaderAsset.QR, HeaderAsset.LOGO)
                : List.of(HeaderAsset.LOGO, HeaderAsset.QR);
    }

    enum HeaderAsset { LOGO, QR }

    private static Image brandLogo(Brand brand, boolean arabic) throws Exception {
        if (brand == null || brand.getBrandCode() == null || brand.getBrandCode().isBlank()) {
            return null;
        }
        String code = brand.getBrandCode().trim().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9-]", "");
        if (code.isBlank()) return null;
        String resource = "/invoice/brands/" + code + (arabic ? "-ar.png" : "-en.png");
        try (InputStream input = SimplifiedTaxInvoicePdfRenderer.class.getResourceAsStream(resource)) {
            if (input == null) return null;
            Image image = Image.getInstance(input.readAllBytes());
            image.scaleToFit(132, 78);
            return image;
        }
    }

    private static Image qrImage(String payload) throws Exception {
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.MARGIN, 1);
        BitMatrix matrix = new QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, 220, 220, hints);
        java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(
                matrix.getWidth(), matrix.getHeight(), java.awt.image.BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < matrix.getWidth(); x++) {
            for (int y = 0; y < matrix.getHeight(); y++) {
                image.setRGB(x, y, matrix.get(x, y) ? 0x000000 : 0xFFFFFF);
            }
        }
        Image pdfImage = Image.getInstance(image, null);
        pdfImage.scaleAbsolute(92, 92);
        return pdfImage;
    }

    private static final class HeaderFooter extends PdfPageEventHelper {
        private final CustomerInvoice invoice;
        private final Fonts fonts;
        private final ReceiptText text;

        private HeaderFooter(CustomerInvoice invoice, Fonts fonts, ReceiptText text) {
            this.invoice = invoice;
            this.fonts = fonts;
            this.text = text;
        }

        @Override
        public void onStartPage(PdfWriter writer, Document document) {
            var canvas = writer.getDirectContentUnder();
            canvas.saveState();
            canvas.setColorFill(Color.WHITE);
            canvas.rectangle(0, 0, document.getPageSize().getWidth(),
                    document.getPageSize().getHeight());
            canvas.fill();
            canvas.restoreState();
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_LEFT,
                    new Phrase(invoice.getInvoiceNumber(), fonts.value(8, invoice.getInvoiceNumber())),
                    document.left(), document.top() + 24, 0);
            if (text.arabic()) {
                PdfPTable footer = new PdfPTable(1);
                footer.setTotalWidth(100);
                PdfPCell cell = cell(fonts.plain(8),
                        text.page() + " " + writer.getPageNumber(), true);
                cell.setBorder(Rectangle.NO_BORDER);
                footer.addCell(cell);
                footer.writeSelectedRows(0, -1, document.right() - 100,
                        document.bottom() - 16, writer.getDirectContent());
            } else {
                ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_RIGHT,
                        new Phrase(text.page() + " " + writer.getPageNumber(), fonts.plain(8)),
                        document.right(), document.bottom() - 24, 0);
            }
        }
    }

    static record ReceiptText(
            boolean arabic,
            String title,
            String simulationNotice,
            String invoiceNumber,
            String invoiceUuid,
            String orderNumber,
            String issueDate,
            String brand,
            String outlet,
            String paymentMethod,
            String seller,
            String vatNumber,
            String crNumber,
            String nationalAddress,
            String customer,
            String customerVat,
            List<String> lineHeaders,
            String itemsSubtotal,
            String lineDiscount,
            String orderDiscount,
            String delivery,
            String taxExclusiveTotal,
            String vatTotal,
            String grandTotal,
            String prepaid,
            String amountDue,
            String qrLabel,
            String page) {
        static ReceiptText forLocale(Locale locale) {
            boolean arabic = locale != null && "ar".equalsIgnoreCase(locale.getLanguage());
            return arabic
                    ? new ReceiptText(true, "فاتورة ضريبية مبسطة",
                            "نسخة تجريبية - غير صالحة للاستخدام الضريبي",
                            "رقم الفاتورة", "معرّف الفاتورة", "رقم الطلب",
                            "تاريخ الإصدار (توقيت الرياض)", "العلامة التجارية", "الفرع",
                            "طريقة الدفع", "البائع", "الرقم الضريبي", "رقم السجل التجاري",
                            "العنوان الوطني", "العميل", "الرقم الضريبي للعميل",
                            List.of("الصنف", "الكمية", "سعر الوحدة", "خصم الصنف",
                                    "المبلغ الخاضع", "نسبة الضريبة", "قيمة الضريبة", "الإجمالي"),
                            "مجموع الأصناف", "خصم الأصناف", "خصم الطلب", "رسوم التوصيل",
                            "الإجمالي غير شامل الضريبة", "ضريبة القيمة المضافة",
                            "الإجمالي شامل الضريبة", "المبلغ المدفوع مسبقاً", "المبلغ المستحق",
                            "رمز الاستجابة السريعة للفاتورة", "الصفحة")
                    : new ReceiptText(false, "Simplified Tax Invoice",
                            "SIMULATION - NOT FOR TAX USE",
                            "Invoice number", "Invoice UUID", "Order number",
                            "Issue date (Asia/Riyadh)", "Brand", "Outlet", "Payment method",
                            "Seller", "VAT number", "Commercial registration number",
                            "National address", "Customer", "Customer VAT number",
                            List.of("Item", "Quantity", "Unit price", "Line discount",
                                    "Taxable amount", "VAT rate", "VAT amount", "Total"),
                            "Items subtotal", "Line discounts", "Order discount", "Delivery fee",
                            "Tax-exclusive total", "VAT total", "Grand total",
                            "Prepaid amount", "Amount due", "Invoice QR code", "Page");
        }

        int runDirection() {
            return arabic ? PdfWriter.RUN_DIRECTION_RTL : PdfWriter.RUN_DIRECTION_LTR;
        }

        int alignment() {
            return arabic ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT;
        }
    }

    private record Fonts(BaseFont base, BaseFont latin) {
        static Fonts load(boolean arabic) {
            if (!arabic) {
                try {
                    BaseFont helvetica = BaseFont.createFont(
                            BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
                    return new Fonts(helvetica, helvetica);
                } catch (Exception exception) {
                    throw new IllegalStateException("English invoice font could not be loaded", exception);
                }
            }
            try (InputStream input = SimplifiedTaxInvoicePdfRenderer.class.getResourceAsStream(
                    "/invoice/fonts/NotoNaskhArabic-Regular.ttf")) {
                if (input == null) {
                    throw new IllegalStateException("Arabic invoice font is missing");
                }
                BaseFont font = BaseFont.createFont(
                        "NotoNaskhArabic-Regular.ttf", BaseFont.IDENTITY_H, BaseFont.EMBEDDED,
                        false, input.readAllBytes(), null);
                BaseFont latin = BaseFont.createFont(
                        BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
                return new Fonts(font, latin);
            } catch (Exception exception) {
                throw new IllegalStateException("Arabic invoice font could not be loaded", exception);
            }
        }

        Font plain(float size) {
            return new Font(base, size, Font.NORMAL, PRIMARY_GREEN);
        }

        Font bold(float size) {
            return new Font(base, size, Font.BOLD, PRIMARY_GREEN);
        }

        Font accent(float size) {
            return new Font(base, size, Font.BOLD, ACCENT_CORAL);
        }

        Font value(float size, String value) {
            return new Font(containsArabic(value) ? base : latin, size, Font.NORMAL, PRIMARY_GREEN);
        }
    }
}
