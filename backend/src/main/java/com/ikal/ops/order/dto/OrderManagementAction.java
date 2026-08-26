package com.ikal.ops.order.dto;

/** Server-owned operational actions exposed to management clients. */
public enum OrderManagementAction {
    ACCEPT,
    SEND_TO_KITCHEN,
    MARK_PREPARING,
    MARK_READY,
    OUT_FOR_DELIVERY,
    COMPLETE,
    CANCEL
}
