package com.ikal.ops.accounting.domain;

public enum InvoiceType {
    SIMPLIFIED_TAX_INVOICE,
    STANDARD_TAX_INVOICE,
    CREDIT_NOTE,
    DEBIT_NOTE;

    public String documentTypeCode() {
        return switch (this) {
            case SIMPLIFIED_TAX_INVOICE, STANDARD_TAX_INVOICE -> "388";
            case CREDIT_NOTE -> "381";
            case DEBIT_NOTE -> "383";
        };
    }

    public String zatcaSubtype() {
        return this == SIMPLIFIED_TAX_INVOICE ? "0200000" : "0100000";
    }

    public String numberPrefix(boolean simulation) {
        String prefix = switch (this) {
            case SIMPLIFIED_TAX_INVOICE -> "SINV";
            case STANDARD_TAX_INVOICE -> "TINV";
            case CREDIT_NOTE -> "CN";
            case DEBIT_NOTE -> "DN";
        };
        return simulation ? "SIM-" + prefix : prefix;
    }
}
