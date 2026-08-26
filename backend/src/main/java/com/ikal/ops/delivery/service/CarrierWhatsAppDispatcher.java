package com.ikal.ops.delivery.service;

import com.ikal.ops.delivery.domain.CarrierWhatsAppDispatch;
import com.ikal.ops.delivery.domain.CarrierWhatsAppDispatchStatus;
import com.ikal.ops.delivery.repository.CarrierWhatsAppDispatchRepository;
import com.ikal.ops.notification.integration.WhatsAppNotificationGateway;
import com.ikal.ops.notification.integration.WhatsAppNotificationRequest;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CarrierWhatsAppDispatcher {
    private final CarrierWhatsAppDispatchRepository dispatches;
    private final Optional<WhatsAppNotificationGateway> gateway;
    private final Clock clock;

    public CarrierWhatsAppDispatcher(CarrierWhatsAppDispatchRepository dispatches,
            Optional<WhatsAppNotificationGateway> gateway, Clock clock) {
        this.dispatches = dispatches;
        this.gateway = gateway;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${ikal.delivery.carrier-whatsapp.poll-delay-ms:2000}")
    @Transactional
    public void dispatchPending() {
        List<CarrierWhatsAppDispatch> pending = dispatches
                .findAllByStatusInAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
                        List.of(CarrierWhatsAppDispatchStatus.PENDING,
                                CarrierWhatsAppDispatchStatus.FAILED),
                        clock.instant(), PageRequest.of(0, 20));
        pending.stream().filter(CarrierWhatsAppDispatch::mayAttempt).forEach(this::deliver);
    }

    private void deliver(CarrierWhatsAppDispatch dispatch) {
        try {
            WhatsAppNotificationGateway provider = gateway.orElseThrow(
                    () -> new IllegalStateException("WhatsApp provider is not configured"));
            provider.deliver(new WhatsAppNotificationRequest(dispatch.getId(),
                    dispatch.getCarrierId(), dispatch.getDestination(),
                    "DELIVERY_ASSIGNED", dispatch.getLocale(), dispatch.getMessage()));
            dispatch.markSent("whatsapp-" + UUID.randomUUID(), clock.instant(), null);
        } catch (RuntimeException error) {
            dispatch.markFailed(error.getMessage(), clock.instant(), null);
        }
        dispatches.save(dispatch);
    }
}
