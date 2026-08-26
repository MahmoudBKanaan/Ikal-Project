package com.ikal.ops.zatca.qr;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * ZATCA Phase-1/2 TLV QR encoder/decoder.
 *
 * <p>Tags 1-5 are required for simplified invoices. Tags 6-9 are Phase 2 cryptographic fields
 * and are only appended when a signer produces them.
 */
public final class ZatcaTlvQr {
    public static final int SELLER_NAME = 1;
    public static final int VAT_NUMBER = 2;
    public static final int TIMESTAMP = 3;
    public static final int TOTAL_WITH_VAT = 4;
    public static final int VAT_TOTAL = 5;
    public static final int XML_HASH = 6;
    public static final int ECDSA_SIGNATURE = 7;
    public static final int ECDSA_PUBLIC_KEY = 8;
    public static final int CERTIFICATE_SIGNATURE = 9;

    private ZatcaTlvQr() {
    }

    public static String encode(Map<Integer, String> tags) {
        Objects.requireNonNull(tags, "tags is required");
        List<byte[]> parts = new ArrayList<>();
        int size = 0;
        for (Map.Entry<Integer, String> entry : tags.entrySet()) {
            if (entry.getKey() == null || entry.getKey() < 1 || entry.getKey() > 9) {
                throw new IllegalArgumentException("QR tag is invalid");
            }
            byte[] value = entry.getValue() == null
                    ? new byte[0]
                    : entry.getValue().getBytes(StandardCharsets.UTF_8);
            if (value.length > 255) {
                throw new IllegalArgumentException("QR tag value exceeds 255 bytes");
            }
            byte[] encoded = new byte[2 + value.length];
            encoded[0] = entry.getKey().byteValue();
            encoded[1] = (byte) value.length;
            System.arraycopy(value, 0, encoded, 2, value.length);
            parts.add(encoded);
            size += encoded.length;
        }
        byte[] tlv = new byte[size];
        int offset = 0;
        for (byte[] part : parts) {
            System.arraycopy(part, 0, tlv, offset, part.length);
            offset += part.length;
        }
        return Base64.getEncoder().encodeToString(tlv);
    }

    public static Map<Integer, String> decode(String payload) {
        if (payload == null || payload.isBlank()) {
            throw new IllegalArgumentException("QR payload is required");
        }
        byte[] tlv = Base64.getDecoder().decode(payload);
        Map<Integer, String> tags = new LinkedHashMap<>();
        int index = 0;
        while (index < tlv.length) {
            if (index + 2 > tlv.length) {
                throw new IllegalArgumentException("truncated QR TLV");
            }
            int tag = tlv[index] & 0xff;
            int length = tlv[index + 1] & 0xff;
            if (index + 2 + length > tlv.length) {
                throw new IllegalArgumentException("truncated QR TLV value");
            }
            String value = new String(tlv, index + 2, length, StandardCharsets.UTF_8);
            tags.put(tag, value);
            index += 2 + length;
        }
        return tags;
    }
}
