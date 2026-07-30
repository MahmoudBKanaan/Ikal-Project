package com.ikal.ops.platformorder.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.platformorder.domain.PlatformOrderPayload;
import com.ikal.ops.platformorder.domain.PlatformPayloadStatus;
import com.ikal.ops.platformorder.dto.ExternalOrderCommand;
import com.ikal.ops.platformorder.repository.PlatformOrderPayloadRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultPlatformPayloadIngestionServiceTest {
    @Mock PlatformOrderPayloadRepository repository;

    @Test
    void validatesNormalizesFingerprintsAndCapturesPayload() {
        UUID channel=UUID.randomUUID(), account=UUID.randomUUID(), id=UUID.randomUUID();
        String raw="{\"orderNumber\":\"١٢٣\"}";
        when(repository.claim(channel,account,"EXT-1",raw,sha256(raw)))
                .thenReturn(Optional.of(new PlatformOrderPayload(id,channel,account,"EXT-1",
                        sha256(raw),PlatformPayloadStatus.RECEIVED,null)));

        var result=service().ingest(new ExternalOrderCommand(channel,account," EXT-1 ",raw));

        assertThat(result.payloadId()).isEqualTo(id);
        assertThat(result.status()).isEqualTo(PlatformPayloadStatus.RECEIVED);
        assertThat(result.duplicate()).isFalse();
        verify(repository,never()).findByExternalKey(channel,account,"EXT-1");
    }

    @Test
    void returnsExistingMetadataForExactDuplicate() {
        UUID channel=UUID.randomUUID(), id=UUID.randomUUID();
        String raw="{}", hash=sha256(raw);
        when(repository.claim(channel,null,"EXT-1",raw,hash)).thenReturn(Optional.empty());
        when(repository.findByExternalKey(channel,null,"EXT-1"))
                .thenReturn(new PlatformOrderPayload(id,channel,null,"EXT-1",hash,
                        PlatformPayloadStatus.PROCESSING,null));

        var result=service().ingest(new ExternalOrderCommand(channel,null,"EXT-1",raw));

        assertThat(result.duplicate()).isTrue();
        assertThat(result.status()).isEqualTo(PlatformPayloadStatus.PROCESSING);
    }

    @Test
    void rejectsExistingExternalIdentityWithChangedContent() {
        UUID channel=UUID.randomUUID(), id=UUID.randomUUID();
        String raw="{\"total\":200}";
        when(repository.claim(channel,null,"EXT-1",raw,sha256(raw))).thenReturn(Optional.empty());
        when(repository.findByExternalKey(channel,null,"EXT-1"))
                .thenReturn(new PlatformOrderPayload(id,channel,null,"EXT-1",
                        sha256("{\"total\":100}"),PlatformPayloadStatus.PROCESSED,UUID.randomUUID()));

        assertThatThrownBy(() -> service().ingest(
                new ExternalOrderCommand(channel,null,"EXT-1",raw)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("external order id was reused with different payload content");
    }

    @Test
    void rejectsMalformedNonObjectAndOversizedJsonBeforeStorage() {
        UUID channel=UUID.randomUUID();
        assertThatThrownBy(() -> service().ingest(
                new ExternalOrderCommand(channel,null,"EXT-1","{bad")))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("rawPayloadJson is invalid JSON");
        assertThatThrownBy(() -> service().ingest(
                new ExternalOrderCommand(channel,null,"EXT-1","[1,2]")))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("rawPayloadJson must be a JSON object");
        String oversized="{\"data\":\""+"x".repeat(DefaultPlatformPayloadIngestionService.MAX_PAYLOAD_BYTES)+"\"}";
        assertThatThrownBy(() -> service().ingest(
                new ExternalOrderCommand(channel,null,"EXT-1",oversized)))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("rawPayloadJson exceeds maximum size");
        verify(repository,never()).claim(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),anyString(),anyString(),anyString());
    }

    private DefaultPlatformPayloadIngestionService service() {
        return new DefaultPlatformPayloadIngestionService(repository,new ObjectMapper());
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
