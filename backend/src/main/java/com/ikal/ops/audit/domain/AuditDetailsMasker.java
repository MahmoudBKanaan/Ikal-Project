package com.ikal.ops.audit.domain;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Masks secrets and sensitive payloads before they enter the append-only audit store. */
public final class AuditDetailsMasker {

    public static final String REDACTED = "[REDACTED]";

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final Set<String> SENSITIVE_EXACT_KEYS = Set.of("cv", "resume", "pan");
    private static final Set<String> SENSITIVE_KEY_PARTS = Set.of(
            "password", "passcode", "pwd", "token", "authorization", "cookie", "session",
            "secret", "apikey", "bearer", "csrf", "otp", "pin", "cardnumber", "cardpan",
            "cvv", "cvc", "iban", "cardexpiry", "salary", "compensation",
            "bankaccount", "paymentdata", "paymentpayload", "rawpayment", "documentcontent",
            "filecontent", "cvcontent", "cvtext", "cvbody", "cvpayload", "resumecontent",
            "resumetext", "resumebody", "resumepayload", "curriculumvitae", "coverletter",
            "documentbody", "documentpayload", "documentbytes", "filebytes", "attachmentcontent",
            "attachmentdata", "binarycontent", "extractedtext", "ocrtext", "base64content",
            "passportscan", "nationalidscan", "iqamascan", "contractcontent", "certificatecontent",
            "privatekey", "accesskey", "secretkey", "nationalid", "iqama",
            "email", "phone", "mobile", "fullname", "dateofbirth", "bankaccountnumber");

    private AuditDetailsMasker() {
    }

    public static String mask(String detailsJson) {
        if (detailsJson == null || detailsJson.isBlank()) {
            return null;
        }
        try {
            JsonNode root = OBJECT_MAPPER.readTree(detailsJson);
            if (root == null || !root.isObject()) {
                throw new IllegalArgumentException("detailsJson must be a JSON object");
            }
            maskObject((ObjectNode) root);
            return OBJECT_MAPPER.writeValueAsString(root);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("detailsJson must be a valid JSON object", exception);
        }
    }

    private static void maskObject(ObjectNode object) {
        Iterator<Map.Entry<String, JsonNode>> fields = object.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> field = fields.next();
            if (isSensitive(field.getKey()) && !isSafeBooleanIndicator(field.getValue())) {
                field.setValue(object.textNode(REDACTED));
            } else {
                maskNode(field.getValue());
            }
        }
    }

    private static boolean isSafeBooleanIndicator(JsonNode value) {
        return value.isBoolean()
                || (value.isTextual()
                && ("true".equalsIgnoreCase(value.textValue())
                || "false".equalsIgnoreCase(value.textValue())));
    }

    private static void maskNode(JsonNode node) {
        if (node instanceof ObjectNode object) {
            maskObject(object);
        } else if (node instanceof ArrayNode array) {
            array.forEach(AuditDetailsMasker::maskNode);
        }
    }

    private static boolean isSensitive(String key) {
        String normalized = key.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        return SENSITIVE_EXACT_KEYS.contains(normalized)
                || SENSITIVE_KEY_PARTS.stream().anyMatch(normalized::contains);
    }
}
