package com.ikal.ops.platformorder.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.integration.domain.*;
import com.ikal.ops.integration.dto.InboxDeduplicationResult;
import com.ikal.ops.integration.repository.*;
import com.ikal.ops.platformorder.domain.*;
import com.ikal.ops.platformorder.repository.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class PlatformOrderWebhookServiceTest {
    private static final Instant NOW=Instant.parse("2026-08-21T12:00:00Z");
    @Mock IntegrationProviderRepository providers;
    @Mock IntegrationAccountRepository accounts;
    @Mock SalesChannelRepository channels;
    @Mock PlatformOrderPayloadRepository payloads;
    @Mock com.ikal.ops.integration.service.InboxEventDeduplicationService deduplication;
    @Mock InboxEventRepository inbox;
    @Mock PlatformOrderWebhookSignatureVerifier signatures;

    @Test void duplicateExternalEventReturnsOriginalPayloadWithoutAdvancingSequence() {
        Fixtures f=fixtures(); UUID payloadId=UUID.randomUUID();
        when(deduplication.claim(eq("JAHEZ"),eq("event-0001"),anyString(),any()))
                .thenReturn(new InboxDeduplicationResult(UUID.randomUUID(),InboxStatus.PROCESSED,true));
        when(payloads.findByProviderEvent("JAHEZ","event-0001"))
                .thenReturn(Optional.of(record(payloadId,f.companyId)));

        var result=service().receive("jahez","event-0001","account-1",10,null,"sig",
                "{\"externalOrderId\":\"order-1\"}".getBytes());

        assertThat(result.duplicate()).isTrue();
        assertThat(result.payloadId()).isEqualTo(payloadId);
        verify(payloads,never()).advanceEventCursor(any(),anyLong(),any());
    }

    @Test void lowerSequenceIsCapturedAndDisplayedAsOutOfOrder() {
        Fixtures f=fixtures(); UUID inboxId=UUID.randomUUID(),payloadId=UUID.randomUUID();
        InboxEvent event=mock(InboxEvent.class);
        when(deduplication.claim(eq("JAHEZ"),eq("event-0002"),anyString(),any()))
                .thenReturn(new InboxDeduplicationResult(inboxId,InboxStatus.RECEIVED,false));
        when(payloads.claimWebhook(eq(f.companyId),eq(f.channelId),eq(f.accountId),
                eq("JAHEZ"),eq("event-0002"),eq("order-2"),eq(9L),isNull(),anyString(),anyString()))
                .thenReturn(Optional.of(PlatformOrderPayload.received(payloadId,f.channelId,
                        f.accountId,"order-2","{\"externalOrderId\":\"order-2\"}","0".repeat(64))));
        when(payloads.advanceEventCursor(f.accountId,9,"event-0002")).thenReturn(false);
        when(inbox.findByIdAndDeletedAtIsNull(inboxId)).thenReturn(Optional.of(event));

        var result=service().receive("jahez","event-0002","account-1",9,null,"sig",
                "{\"externalOrderId\":\"order-2\"}".getBytes());

        assertThat(result.outOfOrder()).isTrue();
        assertThat(result.payloadId()).isEqualTo(payloadId);
        verify(payloads).markFailed(payloadId,"OUT_OF_ORDER",
                "Provider event sequence is older than the accepted cursor");
        verify(event).markProcessing(); verify(event).markProcessed();
    }

    @Test void duplicateExternalOrderIdIsCapturedWithoutCreatingAnotherOrder() {
        Fixtures f=fixtures(); UUID inboxId=UUID.randomUUID(),payloadId=UUID.randomUUID();
        InboxEvent event=mock(InboxEvent.class);
        when(deduplication.claim(eq("JAHEZ"),eq("event-0003"),anyString(),any()))
                .thenReturn(new InboxDeduplicationResult(inboxId,InboxStatus.RECEIVED,false));
        when(payloads.claimWebhook(eq(f.companyId),eq(f.channelId),eq(f.accountId),
                eq("JAHEZ"),eq("event-0003"),eq("order-1"),eq(11L),isNull(),anyString(),anyString()))
                .thenReturn(Optional.of(PlatformOrderPayload.received(payloadId,f.channelId,
                        f.accountId,"order-1","{\"externalOrderId\":\"order-1\"}","0".repeat(64))));
        when(payloads.advanceEventCursor(f.accountId,11,"event-0003")).thenReturn(true);
        when(payloads.findOriginalByExternalOrder(f.companyId,f.channelId,f.accountId,
                "order-1",payloadId)).thenReturn(Optional.of(record(UUID.randomUUID(),f.companyId)));
        when(inbox.findByIdAndDeletedAtIsNull(inboxId)).thenReturn(Optional.of(event));

        var result=service().receive("jahez","event-0003","account-1",11,null,"sig",
                "{\"externalOrderId\":\"order-1\"}".getBytes());

        assertThat(result.outcome()).isEqualTo("DUPLICATE_EXTERNAL_ID");
        assertThat(result.duplicate()).isTrue();
        assertThat(result.payloadId()).isEqualTo(payloadId);
        verify(payloads).markFailed(payloadId,"DUPLICATE_EXTERNAL_ID",
                "External order ID is already owned by an earlier platform event");
    }

    @Test void rejectsStaleAndFutureEventsAfterSignatureButBeforeProviderStateLookup() {
        byte[] body="{\"externalOrderId\":\"order-age\"}".getBytes();

        for (Instant occurredAt : List.of(NOW.minus(Duration.ofMinutes(5)).minusMillis(1),
                NOW.plus(Duration.ofMinutes(1)).plusMillis(1))) {
            assertThatThrownBy(() -> service().receive("jahez","event-age","account-1",1,
                    occurredAt,"sig",body))
                    .isInstanceOf(SecurityException.class)
                    .hasMessage("platform order event timestamp is outside the accepted window");
        }

        verify(signatures,times(2)).verify("JAHEZ","sig",body);
        verifyNoInteractions(providers,accounts,channels,payloads,deduplication,inbox);
    }

    private Fixtures fixtures() {
        UUID providerId=UUID.randomUUID(),accountId=UUID.randomUUID(),companyId=UUID.randomUUID();
        IntegrationProvider provider=mock(IntegrationProvider.class);
        IntegrationAccount account=mock(IntegrationAccount.class);
        SalesChannel channel=mock(SalesChannel.class);
        when(providers.findByCodeAndDeletedAtIsNull("JAHEZ")).thenReturn(Optional.of(provider));
        when(provider.isActive()).thenReturn(true); when(provider.getType()).thenReturn(IntegrationProviderType.ORDER_PLATFORM);
        when(provider.getId()).thenReturn(providerId);
        when(accounts.findByProviderIdAndExternalAccountIdAndDeletedAtIsNull(providerId,"account-1"))
                .thenReturn(Optional.of(account));
        when(account.isActive()).thenReturn(true); lenient().when(account.getId()).thenReturn(accountId);
        lenient().when(account.getIkalCompanyId()).thenReturn(companyId);
        when(channels.findByCodeAndDeletedAtIsNull("JAHEZ")).thenReturn(Optional.of(channel));
        UUID channelId=UUID.randomUUID();
        when(channel.isActive()).thenReturn(true); lenient().when(channel.getId()).thenReturn(channelId);
        return new Fixtures(accountId,companyId,channelId);
    }
    private PlatformOrderWebhookService service() {
        return new PlatformOrderWebhookService(providers,accounts,channels,payloads,deduplication,
                inbox,signatures,new ObjectMapper(),Clock.fixed(NOW,ZoneOffset.UTC));
    }
    private static PlatformOrderRecord record(UUID id,UUID companyId) {
        return new PlatformOrderRecord(id,companyId,UUID.randomUUID(),UUID.randomUUID(),"JAHEZ",
                "event-0001","order-1",10L,null,"0".repeat(64),PlatformPayloadStatus.RECEIVED,
                null,0,null,null,null,Instant.now(),null);
    }
    private record Fixtures(UUID accountId,UUID companyId,UUID channelId) { }
}
