package com.ikal.ops.file.domain;

public enum FilePurpose {
    MENU_IMAGE,
    BRAND_IMAGE,
    BANNER_IMAGE,
    CV,
    EMPLOYEE_DOCUMENT,
    LEGAL_ENTITY_CERTIFICATE,
    CONTENT_IMAGE,
    PROFILE_IMAGE,
    OTHER;

    public boolean requiresSensitiveDownloadAudit() {
        return this == CV || this == EMPLOYEE_DOCUMENT || this == LEGAL_ENTITY_CERTIFICATE;
    }
}
