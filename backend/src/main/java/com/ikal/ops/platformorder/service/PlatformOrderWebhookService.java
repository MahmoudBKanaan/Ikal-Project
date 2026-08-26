package com.ikal.ops.platformorder.service;

import static com.ikal.ops.platformorder.dto.PlatformOrderDtos.WebhookResult;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.integration.domain.*;
import com.ikal.ops.integration.dto.InboxDeduplicationResult;
import com.ikal.ops.integration.repository.*;
import com.ikal.ops.integration.service.InboxEventDeduplicationService;
import com.ikal.ops.platformorder.domain.*;
import com.ikal.ops.platformorder.repository.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

/** Signed, idempotent provider ingress. It captures data but never publishes client-owned totals. */
@Service
public class PlatformOrderWebhookService {
    private static final Duration MAXIMUM_EVENT_AGE = Duration.ofMinutes(5);
    private static final Duration MAXIMUM_FUTURE_SKEW = Duration.ofMinutes(1);
    private final IntegrationProviderRepository providers;
    private final IntegrationAccountRepository accounts;
    private final SalesChannelRepository channels;
    private final PlatformOrderPayloadRepository payloads;
    private final InboxEventDeduplicationService deduplication;
    private final InboxEventRepository inbox;
    private final PlatformOrderWebhookSignatureVerifier signatures;
    private final ObjectMapper json;
    private final Clock clock;

    public PlatformOrderWebhookService(IntegrationProviderRepository providers,
            IntegrationAccountRepository accounts, SalesChannelRepository channels,
            PlatformOrderPayloadRepository payloads, InboxEventDeduplicationService deduplication,
            InboxEventRepository inbox, PlatformOrderWebhookSignatureVerifier signatures,
            ObjectMapper json, Clock clock) {
        this.providers=providers; this.accounts=accounts; this.channels=channels;
        this.payloads=payloads; this.deduplication=deduplication; this.inbox=inbox;
        this.signatures=signatures; this.json=json; this.clock=clock;
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public WebhookResult receive(String providerValue, String eventId, String externalAccountId,
            long sequence, Instant occurredAt, String signature, byte[] body) {
        String provider=provider(providerValue);
        String safeEvent=required(eventId,"Idempotency-Key",255);
        String externalAccount=required(externalAccountId,"X-Platform-Account",255);
        if(sequence<1) throw new IllegalArgumentException("X-Platform-Sequence must be positive");
        if(body==null||body.length==0||body.length>DefaultPlatformPayloadIngestionService.MAX_PAYLOAD_BYTES) {
            throw new IllegalArgumentException("platform order payload size is invalid");
        }
        signatures.verify(provider,signature,body);
        validateEventAge(occurredAt);
        IntegrationProvider providerEntity=providers.findByCodeAndDeletedAtIsNull(provider)
                .filter(value -> value.isActive()
                        && value.getType()==IntegrationProviderType.ORDER_PLATFORM)
                .orElseThrow(() -> new IllegalArgumentException("unknown platform order provider"));
        IntegrationAccount account=accounts
                .findByProviderIdAndExternalAccountIdAndDeletedAtIsNull(
                        providerEntity.getId(),externalAccount)
                .filter(IntegrationAccount::isActive)
                .orElseThrow(() -> new IllegalArgumentException("unknown active platform account"));
        SalesChannel channel=channels.findByCodeAndDeletedAtIsNull(provider)
                .filter(SalesChannel::isActive)
                .orElseThrow(() -> new IllegalArgumentException("active sales channel is missing"));
        String raw=new String(body,StandardCharsets.UTF_8);
        JsonNode root=parse(raw);
        String externalOrderId=required(root.path("externalOrderId").isTextual()
                ? root.path("externalOrderId").asText():null,"externalOrderId",255);
        String hash=sha256(body);
        InboxDeduplicationResult claim=deduplication.claim(provider,safeEvent,hash,clock.instant());
        if(claim.duplicate()) {
            return payloads.findByProviderEvent(provider,safeEvent)
                    .map(value -> new WebhookResult(value.id(),"DUPLICATE",value.status(),true,false))
                    .orElseGet(() -> new WebhookResult(null,"DUPLICATE_OUT_OF_ORDER",null,true,true));
        }
        PlatformOrderPayload captured=payloads.claimWebhook(account.getIkalCompanyId(),channel.getId(),
                account.getId(),provider,safeEvent,externalOrderId,sequence,occurredAt,raw,hash)
                .orElseThrow(() -> new IllegalStateException(
                        "provider event identity conflicts with an existing payload"));
        if(!payloads.advanceEventCursor(account.getId(),sequence,safeEvent)) {
            payloads.markFailed(captured.id(),"OUT_OF_ORDER",
                    "Provider event sequence is older than the accepted cursor");
            completeInbox(claim.inboxEventId());
            return new WebhookResult(captured.id(),"OUT_OF_ORDER",
                    PlatformPayloadStatus.FAILED,false,true);
        }
        if(payloads.findOriginalByExternalOrder(account.getIkalCompanyId(),channel.getId(),
                account.getId(),externalOrderId,captured.id()).isPresent()) {
            payloads.markFailed(captured.id(),"DUPLICATE_EXTERNAL_ID",
                    "External order ID is already owned by an earlier platform event");
            completeInbox(claim.inboxEventId());
            return new WebhookResult(captured.id(),"DUPLICATE_EXTERNAL_ID",
                    PlatformPayloadStatus.FAILED,true,false);
        }
        completeInbox(claim.inboxEventId());
        return new WebhookResult(captured.id(),"RECEIVED",captured.status(),false,false);
    }

    private void completeInbox(UUID id) {
        InboxEvent event=inbox.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new IllegalStateException("inbox claim was not persisted"));
        event.markProcessing(); event.markProcessed(); inbox.save(event);
    }
    private void validateEventAge(Instant occurredAt) {
        if (occurredAt == null) return;
        Instant now = clock.instant();
        if (occurredAt.isBefore(now.minus(MAXIMUM_EVENT_AGE))
                || occurredAt.isAfter(now.plus(MAXIMUM_FUTURE_SKEW))) {
            throw new SecurityException("platform order event timestamp is outside the accepted window");
        }
    }
    private JsonNode parse(String raw) {
        try { JsonNode root=json.readTree(raw); if(root==null||!root.isObject()) throw new Exception(); return root; }
        catch(Exception exception) { throw new IllegalArgumentException("platform order payload must be a JSON object"); }
    }
    private static String provider(String value) {
        String safe=required(value,"provider",80).toUpperCase(Locale.ROOT);
        if(!safe.matches("[A-Z][A-Z0-9_]{0,79}")) throw new IllegalArgumentException("provider is invalid");
        return safe;
    }
    private static String required(String value,String field,int max) {
        if(value==null||value.isBlank()) throw new IllegalArgumentException(field+" is required");
        String safe=value.trim();
        if(safe.length()>max||safe.codePoints().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException(field+" is invalid");
        return safe;
    }
    private static String sha256(byte[] value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value)); }
        catch(NoSuchAlgorithmException exception) { throw new IllegalStateException(exception); }
    }
}
