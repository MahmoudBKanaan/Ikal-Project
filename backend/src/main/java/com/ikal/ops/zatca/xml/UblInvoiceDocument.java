package com.ikal.ops.zatca.xml;

import com.ikal.ops.accounting.domain.CustomerInvoice;
import com.ikal.ops.accounting.domain.CustomerInvoiceLine;
import com.ikal.ops.accounting.domain.InvoiceTaxSubtotal;
import com.ikal.ops.accounting.money.InvoiceRounding;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.zatca.signing.InvoiceSignature;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 * Namespace-aware UBL 2.1 simplified tax invoice builder.
 *
 * <p>Pinned dictionary: ZATCA XML Implementation Standard 2022-08-24, invoice type 388,
 * subtype 0200000 (simplified). Official XSD/Schematron artifacts are not redistributed;
 * structural and business-rule validation is implemented in {@link UblInvoiceValidator}.
 */
public final class UblInvoiceDocument {
    public static final String NS_INVOICE =
            "urn:oasis:names:specification:ubl:schema:xsd:Invoice-2";
    public static final String NS_CBC =
            "urn:oasis:names:specification:ubl:schema:xsd:CommonBasicComponents-2";
    public static final String NS_CAC =
            "urn:oasis:names:specification:ubl:schema:xsd:CommonAggregateComponents-2";
    public static final String CUSTOMIZATION_ID =
            "urn:cen.eu:en16931:2017#compliant#urn:fdc:satusdt:simplified:invoice:1.0";
    public static final String PROFILE_ID = "reporting:1.0";
    private static final ZoneId RIYADH = ZoneId.of("Asia/Riyadh");

    private UblInvoiceDocument() {
    }

    public static Document build(
            CustomerInvoice invoice,
            List<CustomerInvoiceLine> lines,
            List<InvoiceTaxSubtotal> taxGroups,
            Brand brand,
            Outlet outlet,
            InvoiceSignature signature) {
        Objects.requireNonNull(invoice, "invoice is required");
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setExpandEntityReferences(false);
            Document document = factory.newDocumentBuilder().newDocument();
            Element root = document.createElementNS(NS_INVOICE, "Invoice");
            root.setAttribute("xmlns:cbc", NS_CBC);
            root.setAttribute("xmlns:cac", NS_CAC);
            document.appendChild(root);

            appendCbc(document, root, "CustomizationID", CUSTOMIZATION_ID);
            appendCbc(document, root, "ProfileID", PROFILE_ID);
            appendCbc(document, root, "ID", invoice.getInvoiceNumber());
            appendCbc(document, root, "UUID", invoice.getInvoiceUuid().toString());
            var riyadh = invoice.getIssuedAt().atZone(RIYADH);
            appendCbc(document, root, "IssueDate", DateTimeFormatter.ISO_LOCAL_DATE.format(riyadh));
            appendCbc(document, root, "IssueTime",
                    DateTimeFormatter.ofPattern("HH:mm:ss").format(riyadh));
            Element type = document.createElementNS(NS_CBC, "cbc:InvoiceTypeCode");
            type.setAttribute("name", invoice.getInvoiceType().zatcaSubtype());
            type.setTextContent(invoice.getInvoiceType().documentTypeCode());
            root.appendChild(type);
            appendCbc(document, root, "DocumentCurrencyCode", invoice.getCurrency());
            appendCbc(document, root, "TaxCurrencyCode", invoice.getCurrency());
            if (invoice.isSimulation()) {
                appendCbc(document, root, "Note",
                        "SIMULATION / NOT FOR TAX USE — ZATCA development simulator");
            }

            Element orderRef = document.createElementNS(NS_CAC, "cac:OrderReference");
            appendCbc(document, orderRef, "ID",
                    invoice.getOrderNumberSnapshot() == null
                            ? invoice.getOrderId().toString()
                            : invoice.getOrderNumberSnapshot());
            root.appendChild(orderRef);

            appendSupplier(document, root, invoice, brand, outlet);
            appendCustomer(document, root, invoice);
            appendPayment(document, root, invoice);
            appendDeliveryCharge(document, root, invoice);
            appendTaxTotal(document, root, invoice, taxGroups);
            appendLegalMonetaryTotal(document, root, invoice);
            int lineNumber = 1;
            for (CustomerInvoiceLine line : lines) {
                appendLine(document, root, line, invoice.getCurrency(), lineNumber++);
            }
            if (invoice.getQrPayload() != null) {
                Element additional = document.createElementNS(NS_CAC, "cac:AdditionalDocumentReference");
                appendCbc(document, additional, "ID", "QR");
                Element attachment = document.createElementNS(NS_CAC, "cac:Attachment");
                Element binary = document.createElementNS(NS_CBC, "cbc:EmbeddedDocumentBinaryObject");
                binary.setAttribute("mimeCode", "text/plain");
                binary.setTextContent(invoice.getQrPayload());
                attachment.appendChild(binary);
                additional.appendChild(attachment);
                root.appendChild(additional);
            }
            if (signature != null) {
                Element sigRef = document.createElementNS(NS_CAC, "cac:AdditionalDocumentReference");
                appendCbc(document, sigRef, "ID", "InvoiceHash");
                appendCbc(document, sigRef, "UUID", signature.xmlSha256Hex());
                root.appendChild(sigRef);
            }
            return document;
        } catch (RuntimeException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException("UBL invoice XML could not be built", exception);
        }
    }

    private static void appendSupplier(Document document, Element root, CustomerInvoice invoice,
            Brand brand, Outlet outlet) {
        Element party = document.createElementNS(NS_CAC, "cac:AccountingSupplierParty");
        Element inner = document.createElementNS(NS_CAC, "cac:Party");
        Element identification = document.createElementNS(NS_CAC, "cac:PartyIdentification");
        Element id = document.createElementNS(NS_CBC, "cbc:ID");
        id.setAttribute("schemeID", invoice.getSupplierCrScheme() == null ? "CRN" : invoice.getSupplierCrScheme());
        id.setTextContent(invoice.getSupplierCrNumber() == null ? "" : invoice.getSupplierCrNumber());
        identification.appendChild(id);
        inner.appendChild(identification);

        Element address = document.createElementNS(NS_CAC, "cac:PostalAddress");
        appendCbc(document, address, "StreetName", invoice.getSupplierStreet());
        appendCbc(document, address, "BuildingNumber", invoice.getSupplierBuildingNumber());
        if (invoice.getSupplierAdditionalNumber() != null) {
            appendCbc(document, address, "PlotIdentification", invoice.getSupplierAdditionalNumber());
        }
        if (invoice.getSupplierDistrict() != null) {
            appendCbc(document, address, "CitySubdivisionName", invoice.getSupplierDistrict());
        }
        appendCbc(document, address, "CityName", invoice.getSupplierCity());
        appendCbc(document, address, "PostalZone", invoice.getSupplierPostalCode());
        if (invoice.getSupplierProvince() != null) {
            appendCbc(document, address, "CountrySubentity", invoice.getSupplierProvince());
        }
        Element country = document.createElementNS(NS_CAC, "cac:Country");
        appendCbc(document, country, "IdentificationCode", invoice.getSupplierCountryCode());
        address.appendChild(country);
        inner.appendChild(address);

        Element taxScheme = document.createElementNS(NS_CAC, "cac:PartyTaxScheme");
        appendCbc(document, taxScheme, "CompanyID", invoice.getSupplierVatNumber());
        Element scheme = document.createElementNS(NS_CAC, "cac:TaxScheme");
        appendCbc(document, scheme, "ID", "VAT");
        taxScheme.appendChild(scheme);
        inner.appendChild(taxScheme);

        Element legal = document.createElementNS(NS_CAC, "cac:PartyLegalEntity");
        appendCbc(document, legal, "RegistrationName", invoice.getSupplierLegalNameAr());
        inner.appendChild(legal);
        if (brand != null) {
            appendCbc(document, inner, "WebsiteURI", brand.getBrandCode());
        }
        if (outlet != null && invoice.getSupplierBranchIdentifier() != null) {
            appendCbc(document, identification, "ID", invoice.getSupplierBranchIdentifier());
        }
        party.appendChild(inner);
        root.appendChild(party);
    }

    private static void appendCustomer(Document document, Element root, CustomerInvoice invoice) {
        Element party = document.createElementNS(NS_CAC, "cac:AccountingCustomerParty");
        Element inner = document.createElementNS(NS_CAC, "cac:Party");
        Element legal = document.createElementNS(NS_CAC, "cac:PartyLegalEntity");
        appendCbc(document, legal, "RegistrationName",
                invoice.getCustomerName() == null ? "Customer" : invoice.getCustomerName());
        inner.appendChild(legal);
        if (invoice.getCustomerVatNumber() != null) {
            Element tax = document.createElementNS(NS_CAC, "cac:PartyTaxScheme");
            appendCbc(document, tax, "CompanyID", invoice.getCustomerVatNumber());
            inner.appendChild(tax);
        }
        party.appendChild(inner);
        root.appendChild(party);
    }

    private static void appendPayment(Document document, Element root, CustomerInvoice invoice) {
        if (invoice.getPaymentMethod() == null) {
            return;
        }
        Element payment = document.createElementNS(NS_CAC, "cac:PaymentMeans");
        appendCbc(document, payment, "PaymentMeansCode",
                "CASH".equals(invoice.getPaymentMethod()) ? "10" : "48");
        appendCbc(document, payment, "InstructionNote", invoice.getPaymentMethod());
        root.appendChild(payment);
    }

    private static void appendDeliveryCharge(Document document, Element root, CustomerInvoice invoice) {
        if (invoice.getDeliveryCharge() == null || invoice.getDeliveryCharge().signum() == 0) {
            return;
        }
        Element charge = document.createElementNS(NS_CAC, "cac:AllowanceCharge");
        appendCbc(document, charge, "ChargeIndicator", "true");
        appendCbc(document, charge, "AllowanceChargeReason", "Delivery");
        Element amount = document.createElementNS(NS_CBC, "cbc:Amount");
        amount.setAttribute("currencyID", invoice.getCurrency());
        amount.setTextContent(InvoiceRounding.presentString(invoice.getDeliveryCharge()));
        charge.appendChild(amount);
        root.appendChild(charge);
    }

    private static void appendTaxTotal(Document document, Element root, CustomerInvoice invoice,
            List<InvoiceTaxSubtotal> taxGroups) {
        Element taxTotal = document.createElementNS(NS_CAC, "cac:TaxTotal");
        Element taxAmount = document.createElementNS(NS_CBC, "cbc:TaxAmount");
        taxAmount.setAttribute("currencyID", invoice.getCurrency());
        taxAmount.setTextContent(InvoiceRounding.presentString(invoice.getTaxTotal()));
        taxTotal.appendChild(taxAmount);
        if (taxGroups != null) {
            for (InvoiceTaxSubtotal group : taxGroups) {
                Element subtotal = document.createElementNS(NS_CAC, "cac:TaxSubtotal");
                Element taxable = document.createElementNS(NS_CBC, "cbc:TaxableAmount");
                taxable.setAttribute("currencyID", invoice.getCurrency());
                taxable.setTextContent(InvoiceRounding.presentString(group.getTaxableAmount()));
                subtotal.appendChild(taxable);
                Element amount = document.createElementNS(NS_CBC, "cbc:TaxAmount");
                amount.setAttribute("currencyID", invoice.getCurrency());
                amount.setTextContent(InvoiceRounding.presentString(group.getTaxAmount()));
                subtotal.appendChild(amount);
                Element category = document.createElementNS(NS_CAC, "cac:TaxCategory");
                appendCbc(document, category, "ID", group.getVatCategory());
                appendCbc(document, category, "Percent",
                        group.getVatRate().movePointRight(2).stripTrailingZeros().toPlainString());
                if (group.getExemptionReasonCode() != null) {
                    appendCbc(document, category, "TaxExemptionReasonCode", group.getExemptionReasonCode());
                    appendCbc(document, category, "TaxExemptionReason", group.getExemptionReason());
                }
                Element scheme = document.createElementNS(NS_CAC, "cac:TaxScheme");
                appendCbc(document, scheme, "ID", "VAT");
                category.appendChild(scheme);
                subtotal.appendChild(category);
                taxTotal.appendChild(subtotal);
            }
        }
        root.appendChild(taxTotal);
    }

    private static void appendLegalMonetaryTotal(Document document, Element root, CustomerInvoice invoice) {
        Element totals = document.createElementNS(NS_CAC, "cac:LegalMonetaryTotal");
        money(document, totals, "LineExtensionAmount", invoice.getCurrency(),
                invoice.getTaxExclusiveTotal().subtract(invoice.getDeliveryCharge()));
        money(document, totals, "TaxExclusiveAmount", invoice.getCurrency(), invoice.getTaxExclusiveTotal());
        money(document, totals, "TaxInclusiveAmount", invoice.getCurrency(), invoice.getTaxInclusiveTotal());
        money(document, totals, "AllowanceTotalAmount", invoice.getCurrency(), invoice.getOrderDiscountTotal());
        money(document, totals, "ChargeTotalAmount", invoice.getCurrency(), invoice.getDeliveryCharge());
        money(document, totals, "PrepaidAmount", invoice.getCurrency(), invoice.getPrepaidAmount());
        money(document, totals, "PayableAmount", invoice.getCurrency(), invoice.getPayableAmount());
        root.appendChild(totals);
    }

    private static void appendLine(Document document, Element root, CustomerInvoiceLine line,
            String currency, int number) {
        Element invoiceLine = document.createElementNS(NS_CAC, "cac:InvoiceLine");
        appendCbc(document, invoiceLine, "ID", Integer.toString(number));
        Element quantity = document.createElementNS(NS_CBC, "cbc:InvoicedQuantity");
        quantity.setAttribute("unitCode", line.getUnit());
        quantity.setTextContent(line.getQuantity().stripTrailingZeros().toPlainString());
        invoiceLine.appendChild(quantity);
        money(document, invoiceLine, "LineExtensionAmount", currency, line.getTaxableAmount());
        Element item = document.createElementNS(NS_CAC, "cac:Item");
        appendCbc(document, item, "Name", line.getItemNameAr() + " / " + line.getItemNameEn());
        Element classified = document.createElementNS(NS_CAC, "cac:ClassifiedTaxCategory");
        appendCbc(document, classified, "ID", line.getVatCategory());
        appendCbc(document, classified, "Percent",
                line.getVatRate().movePointRight(2).stripTrailingZeros().toPlainString());
        Element scheme = document.createElementNS(NS_CAC, "cac:TaxScheme");
        appendCbc(document, scheme, "ID", "VAT");
        classified.appendChild(scheme);
        item.appendChild(classified);
        invoiceLine.appendChild(item);
        Element price = document.createElementNS(NS_CAC, "cac:Price");
        money(document, price, "PriceAmount", currency, line.getUnitPriceExclusive());
        invoiceLine.appendChild(price);
        root.appendChild(invoiceLine);
    }

    private static void money(Document document, Element parent, String name, String currency,
            java.math.BigDecimal amount) {
        Element element = document.createElementNS(NS_CBC, "cbc:" + name);
        element.setAttribute("currencyID", currency);
        element.setTextContent(InvoiceRounding.presentString(amount));
        parent.appendChild(element);
    }

    private static void appendCbc(Document document, Element parent, String name, String value) {
        Element element = document.createElementNS(NS_CBC, "cbc:" + name);
        element.setTextContent(value == null ? "" : value);
        parent.appendChild(element);
    }
}
