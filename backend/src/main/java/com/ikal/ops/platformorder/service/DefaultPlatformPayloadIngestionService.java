package com.ikal.ops.platformorder.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.platformorder.domain.PlatformOrderPayload;
import com.ikal.ops.platformorder.dto.ExternalOrderCommand;
import com.ikal.ops.platformorder.dto.PlatformPayloadIngestionResult;
import com.ikal.ops.platformorder.repository.PlatformOrderPayloadRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;
import org.springframework.stereotype.Service;

/** Provider-neutral boundary that validates and atomically captures external order payloads. */
@Service
public class DefaultPlatformPayloadIngestionService implements PlatformPayloadIngestionService {
    static final int MAX_PAYLOAD_BYTES = 10 * 1024 * 1024;

    private final PlatformOrderPayloadRepository repository;
    private final ObjectMapper objectMapper;

    public DefaultPlatformPayloadIngestionService(PlatformOrderPayloadRepository repository,
            ObjectMapper objectMapper) {
        this.repository = Objects.requireNonNull(repository, "repository is required");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper is required");
    }

    @Override
    public PlatformPayloadIngestionResult ingest(ExternalOrderCommand command) {
        ExternalOrderCommand normalized = validateAndNormalize(command);
        String hash = sha256(normalized.rawPayloadJson());
        PlatformOrderPayload claimed = repository.claim(normalized.salesChannelId(),
                normalized.integrationAccountId(), normalized.externalOrderId(),
                normalized.rawPayloadJson(), hash).orElse(null);
        if (claimed != null) {
            return result(claimed, false);
        }
        PlatformOrderPayload prior = repository.findByExternalKey(normalized.salesChannelId(),
                normalized.integrationAccountId(), normalized.externalOrderId());
        if (!prior.payloadHash().equals(hash)) {
            throw new IllegalStateException(
                    "external order id was reused with different payload content");
        }
        return result(prior, true);
    }

    private ExternalOrderCommand validateAndNormalize(ExternalOrderCommand command) {
        Objects.requireNonNull(command, "command is required");
        Objects.requireNonNull(command.salesChannelId(), "salesChannelId is required");
        if (command.externalOrderId() == null || command.externalOrderId().isBlank()) {
            throw new IllegalArgumentException("externalOrderId is required");
        }
        String externalId = command.externalOrderId().trim();
        if (externalId.length() > 255) {
            throw new IllegalArgumentException("externalOrderId is too long");
        }
        String raw = command.rawPayloadJson();
        if (raw == null || raw.isBlank()) throw new IllegalArgumentException("rawPayloadJson is required");
        if (raw.getBytes(StandardCharsets.UTF_8).length > MAX_PAYLOAD_BYTES) {
            throw new IllegalArgumentException("rawPayloadJson exceeds maximum size");
        }
        try {
            JsonNode root = objectMapper.readTree(raw);
            if (root == null || !root.isObject()) {
                throw new IllegalArgumentException("rawPayloadJson must be a JSON object");
            }
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("rawPayloadJson is invalid JSON", exception);
        }
        return new ExternalOrderCommand(command.salesChannelId(), command.integrationAccountId(),
                externalId, raw);
    }

    private static PlatformPayloadIngestionResult result(PlatformOrderPayload payload,
            boolean duplicate) {
        return new PlatformPayloadIngestionResult(payload.id(), payload.orderId(), payload.status(),
                duplicate);
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
