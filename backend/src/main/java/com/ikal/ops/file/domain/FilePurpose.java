package com.ikal.ops.file.domain;

public enum FilePurpose {
    MENU_IMAGE,
    CATEGORY_ICON,
    BRAND_IMAGE,
    BANNER_IMAGE,
    CV,
    EMPLOYEE_DOCUMENT,
    LEGAL_ENTITY_CERTIFICATE,
    CONTENT_IMAGE,
    PROFILE_IMAGE,
    COMPLAINT_ATTACHMENT,
    CUSTOMER_INVOICE_PDF,
    CUSTOMER_INVOICE_XML,
    REPORT_EXPORT,
    WASTE_EVIDENCE,
    OTHER;

    public boolean requiresSensitiveDownloadAudit() {
        return this == CV || this == EMPLOYEE_DOCUMENT
                || this == LEGAL_ENTITY_CERTIFICATE || this == COMPLAINT_ATTACHMENT
                || this == CUSTOMER_INVOICE_PDF || this == CUSTOMER_INVOICE_XML
                || this == REPORT_EXPORT || this == WASTE_EVIDENCE;
    }
}
