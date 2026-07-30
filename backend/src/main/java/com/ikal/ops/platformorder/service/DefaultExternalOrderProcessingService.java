package com.ikal.ops.platformorder.service;
import com.ikal.ops.platformorder.domain.PlatformOrderPayload;
import com.ikal.ops.platformorder.domain.PlatformPayloadStatus;
import com.ikal.ops.platformorder.dto.ExternalOrderCommand;
import com.ikal.ops.platformorder.dto.ExternalOrderProcessingResult;
import com.ikal.ops.platformorder.repository.PlatformOrderPayloadRepository;
import com.ikal.ops.platformorder.mapper.PlatformPayloadToOrderCommandMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.stereotype.Service;
@Service
@ConditionalOnBean(ExternalOrderHandler.class)
public class DefaultExternalOrderProcessingService implements ExternalOrderProcessingService {
    private final PlatformOrderPayloadRepository repository; private final ExternalOrderHandler handler;
    private final PlatformPayloadToOrderCommandMapper mapper;
    public DefaultExternalOrderProcessingService(PlatformOrderPayloadRepository repository,
            ExternalOrderHandler handler, PlatformPayloadToOrderCommandMapper mapper) {
        this.repository=Objects.requireNonNull(repository); this.handler=Objects.requireNonNull(handler);
        this.mapper=Objects.requireNonNull(mapper);
    }
    @Override public ExternalOrderProcessingResult process(ExternalOrderCommand command) {
        validate(command); String external=command.externalOrderId().trim();
        String payloadHash=sha256(command.rawPayloadJson());
        ExternalOrderCommand normalized=new ExternalOrderCommand(command.salesChannelId(),
                command.integrationAccountId(),external,command.rawPayloadJson());
        PlatformOrderPayload claimed=repository.claim(command.salesChannelId(),command.integrationAccountId(),
                external,command.rawPayloadJson(),payloadHash).orElse(null);
        if (claimed==null) {
            PlatformOrderPayload prior=repository.findByExternalKey(command.salesChannelId(),command.integrationAccountId(),external);
            if(!prior.payloadHash().equals(payloadHash)) {
                throw new IllegalStateException("external order id was reused with different payload content");
            }
            return new ExternalOrderProcessingResult(prior.id(),prior.orderId(),prior.status(),true);
        }
        repository.markProcessing(claimed.id());
        try {
            UUID orderId=Objects.requireNonNull(handler.createOrder(mapper.map(normalized)),"created order id is required");
            repository.markProcessed(claimed.id(),orderId);
            return new ExternalOrderProcessingResult(claimed.id(),orderId,PlatformPayloadStatus.PROCESSED,false);
        } catch (RuntimeException ex) { repository.markFailed(claimed.id()); throw ex; }
    }
    private static void validate(ExternalOrderCommand c) {
        Objects.requireNonNull(c,"command is required"); Objects.requireNonNull(c.salesChannelId(),"salesChannelId is required");
        if(c.externalOrderId()==null||c.externalOrderId().isBlank()) throw new IllegalArgumentException("externalOrderId is required");
        if(c.rawPayloadJson()==null||c.rawPayloadJson().isBlank()) throw new IllegalArgumentException("rawPayloadJson is required");
    }
    private static String sha256(String value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch(NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
    }
}
