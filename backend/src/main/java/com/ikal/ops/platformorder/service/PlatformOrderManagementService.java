package com.ikal.ops.platformorder.service;

import static com.ikal.ops.platformorder.dto.PlatformOrderDtos.*;

import com.fasterxml.jackson.databind.*;
import com.ikal.ops.audit.*;
import com.ikal.ops.common.api.*;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.integration.domain.IntegrationCommandReceipt;
import com.ikal.ops.integration.repository.IntegrationCommandReceiptRepository;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.platformorder.domain.PlatformPayloadStatus;
import com.ikal.ops.platformorder.dto.ExternalOrderCommand;
import com.ikal.ops.platformorder.mapper.PlatformPayloadToOrderCommandMapper;
import com.ikal.ops.platformorder.repository.*;
import com.ikal.ops.security.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class PlatformOrderManagementService {
    private static final List<String> ACCESS=List.of("integration.manage","platform_order.manage");
    private final PlatformOrderPayloadRepository payloads;
    private final PlatformPayloadToOrderCommandMapper mapper;
    private final PlatformOrderCreator creator;
    private final IntegrationCommandReceiptRepository receipts;
    private final PermissionService permissions;
    private final RestrictedRawPayloadReadService restrictedRaw;
    private final AuditService audit;
    private final ObjectMapper json;
    private final Clock clock;

    public PlatformOrderManagementService(PlatformOrderPayloadRepository payloads,
            PlatformPayloadToOrderCommandMapper mapper, PlatformOrderCreator creator,
            IntegrationCommandReceiptRepository receipts, PermissionService permissions,
            RestrictedRawPayloadReadService restrictedRaw, AuditService audit,
            ObjectMapper json, Clock clock) {
        this.payloads=payloads; this.mapper=mapper; this.creator=creator; this.receipts=receipts;
        this.permissions=permissions; this.restrictedRaw=restrictedRaw; this.audit=audit;
        this.json=json; this.clock=clock;
    }

    public PageResponse<SummaryResponse> search(PaginationRequest page, String provider,
            String externalOrderId, PlatformPayloadStatus status, CurrentUser user) {
        authorize(user);
        String safeProvider=blankToNull(provider)==null?null:provider.trim().toUpperCase(Locale.ROOT);
        String safeExternal=blankToNull(externalOrderId);
        String safeStatus=status==null?null:status.name();
        List<SummaryResponse> content=payloads.search(user.ikalCompanyId(),safeProvider,safeExternal,
                safeStatus,page.size(),page.offset()).stream().map(SummaryResponse::from).toList();
        return PageResponse.of(content,page,payloads.count(user.ikalCompanyId(),safeProvider,
                safeExternal,safeStatus));
    }

    public DetailResponse detail(UUID id, CurrentUser user) {
        authorize(user);
        PlatformOrderRecord value=record(id,user);
        boolean rawAuthorized=user.hasPermission(DefaultRestrictedRawPayloadReadService.RAW_PAYLOAD_READ);
        JsonNode raw=null;
        if(rawAuthorized) {
            try { raw=json.readTree(restrictedRaw.read(id,user)); }
            catch(com.fasterxml.jackson.core.JsonProcessingException exception) {
                throw new IllegalStateException("stored platform payload is invalid",exception);
            }
        }
        return detail(value,rawAuthorized,raw);
    }

    public DetailResponse map(UUID id, String key, CurrentUser user) {
        authorize(user);
        return execute(id,key,"platform-order-map",false,user);
    }

    public DetailResponse reprocess(UUID id, String key, CurrentUser user) {
        authorize(user);
        return execute(id,key,"platform-order-reprocess",true,user);
    }

    private DetailResponse execute(UUID id,String key,String operation,boolean reset,CurrentUser user) {
        String safeKey=safeKey(key); String fingerprint=sha256(operation+"|"+id);
        UUID replay=receipts.findByIkalCompanyIdAndIdempotencyKey(user.ikalCompanyId(),safeKey)
                .map(receipt -> replay(receipt,operation,fingerprint)).orElse(null);
        if(replay!=null) return detail(replay,user);
        PlatformOrderRecord value=record(id,user);
        if(reset) {
            if ("DUPLICATE_EXTERNAL_ID".equals(value.failureCode())
                    || "OUT_OF_ORDER".equals(value.failureCode())) {
                throw new IllegalStateException(
                        "duplicate and out-of-order platform events cannot be reprocessed");
            }
            payloads.resetFailed(id);
        } else if(value.status()!=PlatformPayloadStatus.RECEIVED) {
            throw new IllegalStateException("only a received payload can be mapped");
        }
        payloads.markProcessing(id);
        String raw=payloads.findRestrictedRawPayloadByIdAndCompanyId(id,user.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("platform_order_payload"));
        CreateOrderCommand command;
        try {
            command=mapper.map(new ExternalOrderCommand(value.salesChannelId(),
                    value.integrationAccountId(),value.externalOrderId(),raw));
        } catch(RuntimeException exception) {
            payloads.markFailed(id,"MAPPING_ERROR",safeMessage(exception));
            saveReceipt(user,safeKey,operation,fingerprint,id);
            return detail(id,user);
        }
        try {
            UUID orderId=creator.create(command,kitchenId(raw),user);
            payloads.markProcessed(id,orderId);
            audit.record(AuditCommand.of(user.ikalCompanyId(),null,user.userId(),
                    "platform_order.mapped","PLATFORM_ORDER_PAYLOAD",id));
        } catch(RuntimeException exception) {
            payloads.markFailed(id,"ORDER_CREATION_ERROR",safeMessage(exception));
        }
        saveReceipt(user,safeKey,operation,fingerprint,id);
        return detail(id,user);
    }

    private PlatformOrderRecord record(UUID id,CurrentUser user) {
        return payloads.findRecordByIdAndCompanyId(id,user.ikalCompanyId(),false)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("platform_order_payload"));
    }
    private DetailResponse detail(PlatformOrderRecord value,boolean rawAuthorized,JsonNode raw) {
        return new DetailResponse(SummaryResponse.from(value),value.salesChannelId(),
                value.integrationAccountId(),value.payloadHash(),value.lastError(),
                value.lastAttemptAt(),true,rawAuthorized,raw,validateMapping(value));
    }
    private MappingValidationResponse validateMapping(PlatformOrderRecord value) {
        if ("DUPLICATE_EXTERNAL_ID".equals(value.failureCode())) {
            return new MappingValidationResponse(false,
                    "External order ID belongs to an earlier event",null,null,0);
        }
        if ("OUT_OF_ORDER".equals(value.failureCode())) {
            return new MappingValidationResponse(false,
                    "Provider event is out of order and cannot be mapped",null,null,0);
        }
        try {
            String raw=payloads.findRestrictedRawPayloadByIdAndCompanyId(
                    value.id(),value.ikalCompanyId()).orElseThrow(() ->
                    NotFoundOrAccessDeniedException.forResource("platform_order_payload"));
            CreateOrderCommand command=mapper.map(new ExternalOrderCommand(value.salesChannelId(),
                    value.integrationAccountId(),value.externalOrderId(),raw));
            return new MappingValidationResponse(true,null,command.brandId(),command.outletId(),
                    command.items().size());
        } catch (RuntimeException exception) {
            return new MappingValidationResponse(false,safeMessage(exception),null,null,0);
        }
    }
    private void authorize(CurrentUser user) {
        permissions.requireAny(user,ACCESS,RequiredScope.ikalCompany(user.ikalCompanyId()));
    }
    private UUID replay(IntegrationCommandReceipt value,String operation,String fingerprint) {
        if(!value.getOperation().equals(operation)||!value.getRequestFingerprint().equals(fingerprint))
            throw new IllegalStateException("Idempotency-Key was reused with a different platform order command");
        return value.getResourceId();
    }
    private void saveReceipt(CurrentUser user,String key,String operation,String fingerprint,UUID id) {
        receipts.save(new IntegrationCommandReceipt(user.ikalCompanyId(),key,operation,
                fingerprint,id,clock.instant()));
    }
    private UUID kitchenId(String raw) {
        try { JsonNode value=json.readTree(raw).get("kitchenId");
            return value==null||value.isNull()?null:UUID.fromString(value.asText()); }
        catch(Exception exception) { throw new IllegalArgumentException("kitchenId is invalid"); }
    }
    private static String blankToNull(String value) { return value==null||value.isBlank()?null:value.trim(); }
    private static String safeKey(String key) {
        if(key==null||!key.trim().matches("[A-Za-z0-9._:-]{8,128}"))
            throw new IllegalArgumentException("Idempotency-Key is required and must be 8-128 safe characters");
        return key.trim();
    }
    private static String sha256(String value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch(NoSuchAlgorithmException exception) { throw new IllegalStateException(exception); }
    }
    private static String safeMessage(RuntimeException exception) {
        String value=exception.getMessage();
        if(value==null||value.isBlank()) value=exception.getClass().getSimpleName();
        return value.length()<=1000?value:value.substring(0,1000);
    }
}
