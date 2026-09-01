package com.ikal.ops.kitchen.dto;

import java.util.UUID;

/** Durable automatic-print state returned with a newly created cashier order. */
public record ThermalBillPrintResult(
        UUID jobId,
        String status,
        String printerName) {
}
