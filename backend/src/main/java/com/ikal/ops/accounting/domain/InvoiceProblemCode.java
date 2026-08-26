package com.ikal.ops.accounting.domain;

import org.springframework.http.HttpStatus;

/** Stable invoice/receipt problem codes returned to clients. */
public enum InvoiceProblemCode {
    LEGAL_ENTITY_CLIENT_SUPPLIED(
            "LEGAL_ENTITY_CLIENT_SUPPLIED",
            HttpStatus.UNPROCESSABLE_ENTITY,
            "The client must not supply a legal entity.",
            "لا يجوز للعميل تحديد الكيان القانوني."),
    LEGAL_ENTITY_MISSING(
            "LEGAL_ENTITY_MISSING",
            HttpStatus.UNPROCESSABLE_ENTITY,
            "The selected brand has no associated legal entity.",
            "العلامة التجارية المحددة غير مرتبطة بكيان قانوني."),
    LEGAL_ENTITY_NOT_ACTIVE(
            "LEGAL_ENTITY_NOT_ACTIVE",
            HttpStatus.UNPROCESSABLE_ENTITY,
            "The issuing legal entity is not active.",
            "الكيان القانوني المُصدر غير نشط."),
    LEGAL_ENTITY_BRAND_OUTLET_MISMATCH(
            "LEGAL_ENTITY_BRAND_OUTLET_MISMATCH",
            HttpStatus.UNPROCESSABLE_ENTITY,
            "The outlet legal entity does not match the brand legal entity.",
            "الكيان القانوني للفرع لا يطابق الكيان القانوني للعلامة التجارية."),
    LEGAL_ENTITY_VAT_NUMBER_MISSING(
            "LEGAL_ENTITY_VAT_NUMBER_MISSING",
            HttpStatus.UNPROCESSABLE_ENTITY,
            "The issuing legal entity is missing a VAT registration number.",
            "الكيان القانوني المُصدر لا يحتوي على رقم تسجيل ضريبي."),
    LEGAL_ENTITY_ADDRESS_INCOMPLETE(
            "LEGAL_ENTITY_ADDRESS_INCOMPLETE",
            HttpStatus.UNPROCESSABLE_ENTITY,
            "The issuing legal entity address is incomplete.",
            "عنوان الكيان القانوني المُصدر غير مكتمل."),
    LEGAL_ENTITY_ZATCA_PROFILE_MISSING(
            "LEGAL_ENTITY_ZATCA_PROFILE_MISSING",
            HttpStatus.UNPROCESSABLE_ENTITY,
            "The issuing legal entity has no ZATCA profile.",
            "الكيان القانوني المُصدر لا يحتوي على ملف هيئة الزكاة."),
    LEGAL_ENTITY_NOT_PRODUCTION_APPROVED(
            "LEGAL_ENTITY_NOT_PRODUCTION_APPROVED",
            HttpStatus.UNPROCESSABLE_ENTITY,
            "Production invoice issuance is not approved for this legal entity.",
            "إصدار الفواتير الإنتاجية غير معتمد لهذا الكيان القانوني."),
    RECEIPT_NOT_ELIGIBLE(
            "RECEIPT_NOT_ELIGIBLE",
            HttpStatus.UNPROCESSABLE_ENTITY,
            "This order is not eligible for a simplified tax invoice.",
            "هذا الطلب غير مؤهل لفاتورة ضريبية مبسطة."),
    RECEIPT_DATA_INCOMPLETE(
            "RECEIPT_DATA_INCOMPLETE",
            HttpStatus.UNPROCESSABLE_ENTITY,
            "The stored order snapshot is insufficient to issue an invoice.",
            "بيانات الطلب المحفوظة غير كافية لإصدار فاتورة."),
    RECEIPT_NOT_FOUND(
            "RECEIPT_NOT_FOUND",
            HttpStatus.NOT_FOUND,
            "No invoice has been issued for this order.",
            "لم يتم إصدار فاتورة لهذا الطلب."),
    IDEMPOTENCY_KEY_REQUIRED(
            "IDEMPOTENCY_KEY_REQUIRED",
            HttpStatus.BAD_REQUEST,
            "Idempotency-Key is required.",
            "مفتاح عدم التكرار مطلوب."),
    IDEMPOTENCY_CONFLICT(
            "IDEMPOTENCY_CONFLICT",
            HttpStatus.CONFLICT,
            "Idempotency-Key was reused with a different request.",
            "أُعيد استخدام مفتاح عدم التكرار مع طلب مختلف.");

    private final String code;
    private final HttpStatus status;
    private final String messageEn;
    private final String messageAr;

    InvoiceProblemCode(String code, HttpStatus status, String messageEn, String messageAr) {
        this.code = code;
        this.status = status;
        this.messageEn = messageEn;
        this.messageAr = messageAr;
    }

    public String code() {
        return code;
    }

    public HttpStatus status() {
        return status;
    }

    public String messageEn() {
        return messageEn;
    }

    public String messageAr() {
        return messageAr;
    }
}
