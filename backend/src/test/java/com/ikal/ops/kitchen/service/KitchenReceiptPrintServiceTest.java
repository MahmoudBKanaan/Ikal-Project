package com.ikal.ops.kitchen.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class KitchenReceiptPrintServiceTest {
    @Test
    void removesReceiptControlSequencesAndLineBreaksFromUntrustedText() {
        assertThat(KitchenReceiptPrintService.safeLine("No onions\n\u001dV\u0000 please"))
                .isEqualTo("No onions V please");
    }
}
