package com.ikal.ops.zatca.xml;

import java.util.ArrayList;
import java.util.List;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * Structural / business-rule validation for the simplified UBL invoice.
 *
 * <p>Official ZATCA XSD + Schematron from the ZATCA e-invoicing SDK (2022-08-24 dictionary)
 * are not bundled. Drop those artifacts under {@code classpath:zatca/xsd} to enable official
 * schema validation later. This validator implements the required identifiers and totals.
 */
public final class UblInvoiceValidator {
    private UblInvoiceValidator() {
    }

    public static ValidationResult validate(Document document) {
        List<String> violations = new ArrayList<>();
        Element root = document.getDocumentElement();
        if (root == null || !"Invoice".equals(root.getLocalName())) {
            violations.add("Root element must be Invoice");
            return new ValidationResult(false, violations);
        }
        requireText(root, "CustomizationID", UblInvoiceDocument.CUSTOMIZATION_ID, violations);
        requireText(root, "ProfileID", UblInvoiceDocument.PROFILE_ID, violations);
        requirePresent(root, "ID", violations);
        requirePresent(root, "UUID", violations);
        requirePresent(root, "IssueDate", violations);
        requirePresent(root, "IssueTime", violations);
        requireText(root, "DocumentCurrencyCode", "SAR", violations);
        Element type = first(root, "InvoiceTypeCode");
        if (type == null) {
            violations.add("InvoiceTypeCode is required");
        } else {
            if (!"388".equals(type.getTextContent())) {
                violations.add("InvoiceTypeCode must be 388 for a tax invoice");
            }
            if (!"0200000".equals(type.getAttribute("name"))) {
                violations.add("Simplified invoice subtype must be 0200000");
            }
        }
        if (first(root, "AccountingSupplierParty") == null) {
            violations.add("AccountingSupplierParty is required");
        }
        if (first(root, "LegalMonetaryTotal") == null) {
            violations.add("LegalMonetaryTotal is required");
        }
        if (root.getElementsByTagNameNS(UblInvoiceDocument.NS_CAC, "InvoiceLine").getLength() < 1) {
            violations.add("At least one InvoiceLine is required");
        }
        return new ValidationResult(violations.isEmpty(), violations);
    }

    private static void requirePresent(Element root, String localName, List<String> violations) {
        if (first(root, localName) == null || text(first(root, localName)).isBlank()) {
            violations.add(localName + " is required");
        }
    }

    private static void requireText(Element root, String localName, String expected, List<String> violations) {
        Element element = first(root, localName);
        if (element == null || !expected.equals(text(element))) {
            violations.add(localName + " must be " + expected);
        }
    }

    private static Element first(Element root, String localName) {
        NodeList cbc = root.getElementsByTagNameNS(UblInvoiceDocument.NS_CBC, localName);
        if (cbc.getLength() > 0) {
            return (Element) cbc.item(0);
        }
        NodeList cac = root.getElementsByTagNameNS(UblInvoiceDocument.NS_CAC, localName);
        return cac.getLength() == 0 ? null : (Element) cac.item(0);
    }

    private static String text(Element element) {
        return element.getTextContent() == null ? "" : element.getTextContent().trim();
    }

    public record ValidationResult(boolean valid, List<String> violations) {
        public ValidationResult {
            violations = List.copyOf(violations);
        }
    }
}
