package com.ikal.ops.hr.dto;

/** Privacy-minimized aggregate document alert used by the employee directory. */
public enum EmployeeDocumentExpiryIndicator {
    NONE,
    CURRENT,
    EXPIRING_SOON,
    EXPIRED
}
