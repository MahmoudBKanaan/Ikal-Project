package com.ikal.ops.platformorder.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.platformorder.domain.PlatformOrderPayload;
import com.ikal.ops.platformorder.domain.PlatformPayloadStatus;
import com.ikal.ops.platformorder.dto.ExternalOrderCommand;
import com.ikal.ops.platformorder.repository.PlatformOrderPayloadRepository;
import com.ikal.ops.platformorder.mapper.PlatformPayloadToOrderCommandMapper;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import java.util.Optional;
import java.util.UUID;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultExternalOrderProcessingServiceTest {
    @Mock PlatformOrderPayloadRepository repository;
    @Mock ExternalOrderHandler handler;
    @Mock PlatformPayloadToOrderCommandMapper mapper;

    @Test
    void processesAClaimedExternalOrderExactlyOnce() {
        UUID channel=UUID.randomUUID(), payload=UUID.randomUUID(), order=UUID.randomUUID();
        ExternalOrderCommand command=new ExternalOrderCommand(channel,null," EXT-42 ","{\"id\":42}");
        when(repository.claim(org.mockito.ArgumentMatchers.eq(channel),
                org.mockito.ArgumentMatchers.isNull(),org.mockito.ArgumentMatchers.eq("EXT-42"),
                org.mockito.ArgumentMatchers.eq("{\"id\":42}"),anyString()))
                .thenReturn(Optional.of(new PlatformOrderPayload(payload,channel,null,"EXT-42","a".repeat(64),
                        PlatformPayloadStatus.RECEIVED,null)));
        ExternalOrderCommand normalized=new ExternalOrderCommand(channel,null,"EXT-42","{\"id\":42}");
        CreateOrderCommand internal=internal(channel,null,"EXT-42");
        when(mapper.map(normalized)).thenReturn(internal);
        when(handler.createOrder(internal)).thenReturn(order);

        var result=service().process(command);

        assertThat(result.duplicate()).isFalse();
        assertThat(result.orderId()).isEqualTo(order);
        verify(repository).markProcessing(payload);
        verify(repository).markProcessed(payload,order);
    }

    @Test
    void duplicateDeliveryReturnsPriorResultWithoutCreatingAnotherOrder() {
        UUID channel=UUID.randomUUID(), payload=UUID.randomUUID(), order=UUID.randomUUID();
        ExternalOrderCommand command=new ExternalOrderCommand(channel,null,"EXT-42","{\"retry\":true}");
        when(repository.claim(org.mockito.ArgumentMatchers.eq(channel),
                org.mockito.ArgumentMatchers.isNull(),org.mockito.ArgumentMatchers.eq("EXT-42"),
                anyString(),anyString())).thenReturn(Optional.empty());
        when(repository.findByExternalKey(channel,null,"EXT-42"))
                .thenReturn(new PlatformOrderPayload(payload,channel,null,"EXT-42",sha256("{\"retry\":true}"),
                        PlatformPayloadStatus.PROCESSED,order));

        var result=service().process(command);

        assertThat(result.duplicate()).isTrue();
        assertThat(result.orderId()).isEqualTo(order);
        verify(handler,never()).createOrder(any());
        verify(repository,never()).markProcessing(any());
    }

    @Test
    void duplicateWhileOriginalDeliveryIsProcessingReturnsInFlightState() {
        UUID channel=UUID.randomUUID(), account=UUID.randomUUID(), payload=UUID.randomUUID();
        String raw="{\"externalOrder\":\"A-10\"}";
        ExternalOrderCommand command=new ExternalOrderCommand(channel,account,"A-10",raw);
        when(repository.claim(channel,account,"A-10",raw,sha256(raw)))
                .thenReturn(Optional.empty());
        when(repository.findByExternalKey(channel,account,"A-10"))
                .thenReturn(new PlatformOrderPayload(payload,channel,account,"A-10",sha256(raw),
                        PlatformPayloadStatus.PROCESSING,null));

        var result=service().process(command);

        assertThat(result.payloadId()).isEqualTo(payload);
        assertThat(result.status()).isEqualTo(PlatformPayloadStatus.PROCESSING);
        assertThat(result.orderId()).isNull();
        assertThat(result.duplicate()).isTrue();
        verify(handler,never()).createOrder(any());
        verify(repository,never()).markProcessing(any());
        verify(repository,never()).markFailed(any());
    }

    @Test
    void externalIdentityIncludesIntegrationAccountNamespace() {
        UUID channel=UUID.randomUUID(), account=UUID.randomUUID(), payload=UUID.randomUUID(), order=UUID.randomUUID();
        String raw="{}";
        ExternalOrderCommand command=new ExternalOrderCommand(channel,account,"EXT-1",raw);
        CreateOrderCommand internal=internal(channel,account,"EXT-1");
        when(repository.claim(channel,account,"EXT-1",raw,sha256(raw)))
                .thenReturn(Optional.of(new PlatformOrderPayload(payload,channel,account,"EXT-1",
                        sha256(raw),PlatformPayloadStatus.RECEIVED,null)));
        when(mapper.map(command)).thenReturn(internal);
        when(handler.createOrder(internal)).thenReturn(order);

        assertThat(service().process(command).duplicate()).isFalse();

        verify(repository).claim(channel,account,"EXT-1",raw,sha256(raw));
        verify(repository,never()).findByExternalKey(any(),any(),anyString());
        verify(handler).createOrder(internal);
    }

    @Test
    void rejectsExternalIdReuseWithDifferentPayloadWithoutCreatingOrder() {
        UUID channel=UUID.randomUUID(), payload=UUID.randomUUID();
        ExternalOrderCommand command=new ExternalOrderCommand(channel,null,"EXT-42","{\"amount\":200}");
        when(repository.claim(org.mockito.ArgumentMatchers.eq(channel),
                org.mockito.ArgumentMatchers.isNull(),org.mockito.ArgumentMatchers.eq("EXT-42"),
                anyString(),anyString())).thenReturn(Optional.empty());
        when(repository.findByExternalKey(channel,null,"EXT-42"))
                .thenReturn(new PlatformOrderPayload(payload,channel,null,"EXT-42",
                        sha256("{\"amount\":100}"),PlatformPayloadStatus.PROCESSED,UUID.randomUUID()));

        assertThatThrownBy(() -> service().process(command))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("external order id was reused with different payload content");
        verify(handler,never()).createOrder(any());
        verify(repository,never()).markProcessing(any());
    }

    @Test
    void recordsFailedClaimWhenOrderMappingFails() {
        UUID channel=UUID.randomUUID(), payload=UUID.randomUUID();
        ExternalOrderCommand command=new ExternalOrderCommand(channel,UUID.randomUUID(),"EXT-9","{}");
        when(repository.claim(org.mockito.ArgumentMatchers.eq(channel),
                org.mockito.ArgumentMatchers.eq(command.integrationAccountId()),
                org.mockito.ArgumentMatchers.eq("EXT-9"),anyString(),anyString()))
                .thenReturn(Optional.of(new PlatformOrderPayload(payload,channel,command.integrationAccountId(),
                        "EXT-9","a".repeat(64),PlatformPayloadStatus.RECEIVED,null)));
        when(mapper.map(command)).thenThrow(new IllegalStateException("mapping failed"));

        assertThatThrownBy(() -> service().process(command))
                .isInstanceOf(IllegalStateException.class).hasMessage("mapping failed");
        verify(repository).markFailed(payload);
        verify(repository,never()).markProcessed(any(),any());
    }

    private DefaultExternalOrderProcessingService service() {
        return new DefaultExternalOrderProcessingService(repository,handler,mapper);
    }

    private static CreateOrderCommand internal(UUID channel, UUID account, String external) {
        return new CreateOrderCommand(UUID.randomUUID(),UUID.randomUUID(),channel,account,external,
                OrderType.PLATFORM_DELIVERY,null,List.of(new CreateOrderItemCommand(
                        UUID.randomUUID(),1,List.of(),List.of())));
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new AssertionError(exception);
        }
    }
}
