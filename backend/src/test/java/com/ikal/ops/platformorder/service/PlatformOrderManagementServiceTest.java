package com.ikal.ops.platformorder.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.integration.repository.IntegrationCommandReceiptRepository;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.*;
import com.ikal.ops.platformorder.domain.PlatformPayloadStatus;
import com.ikal.ops.platformorder.mapper.PlatformPayloadToOrderCommandMapper;
import com.ikal.ops.platformorder.repository.*;
import com.ikal.ops.security.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class PlatformOrderManagementServiceTest {
    @Mock PlatformOrderPayloadRepository payloads;
    @Mock PlatformPayloadToOrderCommandMapper mapper;
    @Mock PlatformOrderCreator creator;
    @Mock IntegrationCommandReceiptRepository receipts;
    @Mock PermissionService permissions;
    @Mock RestrictedRawPayloadReadService restrictedRaw;
    @Mock AuditService audit;

    @Test void mappingFailureIsPersistedForInspection() {
        UUID id=UUID.randomUUID(); CurrentUser user=user();
        when(receipts.findByIkalCompanyIdAndIdempotencyKey(user.ikalCompanyId(),"map-key-0001"))
                .thenReturn(Optional.empty());
        when(payloads.findRecordByIdAndCompanyId(id,user.ikalCompanyId(),false))
                .thenReturn(Optional.of(record(id,user.ikalCompanyId(),PlatformPayloadStatus.RECEIVED,null,null)))
                .thenReturn(Optional.of(record(id,user.ikalCompanyId(),PlatformPayloadStatus.FAILED,"MAPPING_ERROR",null)));
        when(payloads.findRestrictedRawPayloadByIdAndCompanyId(id,user.ikalCompanyId()))
                .thenReturn(Optional.of("{\"externalOrderId\":\"order-1\"}"));
        when(mapper.map(any())).thenThrow(new IllegalArgumentException("brandId is required"));

        var result=service().map(id,"map-key-0001",user);

        assertThat(result.summary().status()).isEqualTo(PlatformPayloadStatus.FAILED);
        assertThat(result.summary().failureCode()).isEqualTo("MAPPING_ERROR");
        assertThat(result.mappingValidation().valid()).isFalse();
        assertThat(result.mappingValidation().issue()).isEqualTo("brandId is required");
        verify(payloads).markFailed(id,"MAPPING_ERROR","brandId is required");
        verifyNoInteractions(creator);
    }

    @Test void duplicateExternalIdCannotBeReprocessed() {
        UUID id=UUID.randomUUID(); CurrentUser user=user();
        when(receipts.findByIkalCompanyIdAndIdempotencyKey(user.ikalCompanyId(),"retry-key-02"))
                .thenReturn(Optional.empty());
        when(payloads.findRecordByIdAndCompanyId(id,user.ikalCompanyId(),false))
                .thenReturn(Optional.of(record(id,user.ikalCompanyId(),PlatformPayloadStatus.FAILED,
                        "DUPLICATE_EXTERNAL_ID",null)));

        assertThatThrownBy(() -> service().reprocess(id,"retry-key-02",user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cannot be reprocessed");
        verify(payloads,never()).resetFailed(any());
    }

    @Test void reprocessResetsFailedPayloadAndCreatesAuthoritativeOrder() {
        UUID id=UUID.randomUUID(),orderId=UUID.randomUUID(); CurrentUser user=user();
        when(receipts.findByIkalCompanyIdAndIdempotencyKey(user.ikalCompanyId(),"retry-key-01"))
                .thenReturn(Optional.empty());
        when(payloads.findRecordByIdAndCompanyId(id,user.ikalCompanyId(),false))
                .thenReturn(Optional.of(record(id,user.ikalCompanyId(),PlatformPayloadStatus.FAILED,"MAPPING_ERROR",null)))
                .thenReturn(Optional.of(record(id,user.ikalCompanyId(),PlatformPayloadStatus.PROCESSED,null,orderId)));
        when(payloads.findRestrictedRawPayloadByIdAndCompanyId(id,user.ikalCompanyId()))
                .thenReturn(Optional.of("{\"externalOrderId\":\"order-1\"}"));
        CreateOrderCommand command=new CreateOrderCommand(UUID.randomUUID(),null,UUID.randomUUID(),
                UUID.randomUUID(),"order-1",OrderType.PICKUP,null,
                List.of(new CreateOrderItemCommand(UUID.randomUUID(),1,List.of(),List.of())));
        when(mapper.map(any())).thenReturn(command);
        when(creator.create(command,null,user)).thenReturn(orderId);

        var result=service().reprocess(id,"retry-key-01",user);

        assertThat(result.summary().status()).isEqualTo(PlatformPayloadStatus.PROCESSED);
        assertThat(result.summary().orderId()).isEqualTo(orderId);
        InOrder order=inOrder(payloads,creator);
        order.verify(payloads).resetFailed(id); order.verify(payloads).markProcessing(id);
        order.verify(creator).create(command,null,user); order.verify(payloads).markProcessed(id,orderId);
    }

    private PlatformOrderManagementService service() {
        return new PlatformOrderManagementService(payloads,mapper,creator,receipts,permissions,
                restrictedRaw,audit,new ObjectMapper(),
                Clock.fixed(Instant.parse("2026-08-21T12:00:00Z"),ZoneOffset.UTC));
    }
    private static CurrentUser user() {
        return new CurrentUser(UUID.randomUUID(),UUID.randomUUID(),"operator",
                Set.of("platform_order.manage"),Set.of());
    }
    private static PlatformOrderRecord record(UUID id,UUID companyId,PlatformPayloadStatus status,
            String failureCode,UUID orderId) {
        return new PlatformOrderRecord(id,companyId,UUID.randomUUID(),UUID.randomUUID(),"JAHEZ",
                "event-1","order-1",10L,null,"0".repeat(64),status,orderId,
                status==PlatformPayloadStatus.RECEIVED?0:1,failureCode,
                failureCode==null?null:"mapping failed",null,Instant.now(),null);
    }
}
