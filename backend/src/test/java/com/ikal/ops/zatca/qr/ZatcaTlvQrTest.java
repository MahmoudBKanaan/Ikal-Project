package com.ikal.ops.zatca.qr;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ZatcaTlvQrTest {
    @Test
    void encodesAndDecodesRequiredPhaseOneAndTwoTags() {
        Map<Integer, String> tags = new LinkedHashMap<>();
        tags.put(ZatcaTlvQr.SELLER_NAME, "شركة التطوير");
        tags.put(ZatcaTlvQr.VAT_NUMBER, "399999999900003");
        tags.put(ZatcaTlvQr.TIMESTAMP, "2026-08-18T12:00:00Z");
        tags.put(ZatcaTlvQr.TOTAL_WITH_VAT, "46.00");
        tags.put(ZatcaTlvQr.VAT_TOTAL, "6.00");
        tags.put(ZatcaTlvQr.XML_HASH, "abc");
        tags.put(ZatcaTlvQr.ECDSA_SIGNATURE, "sig");
        tags.put(ZatcaTlvQr.ECDSA_PUBLIC_KEY, "pub");
        String payload = ZatcaTlvQr.encode(tags);
        assertThat(ZatcaTlvQr.decode(payload)).containsExactlyEntriesOf(tags);
    }
}
