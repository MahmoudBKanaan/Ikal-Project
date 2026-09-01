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
    private final Optional<CarrierWhatsAppDispatchRepository> dispatches;
    private final Optional<WhatsAppNotificationGateway> gateway;
    private final Clock clock;

    public CarrierWhatsAppDispatcher(Optional<CarrierWhatsAppDispatchRepository> dispatches,
            Optional<WhatsAppNotificationGateway> gateway, Clock clock) {
        this.dispatches = dispatches;
        this.gateway = gateway;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${ikal.delivery.carrier-whatsapp.poll-delay-ms:2000}")
    @Transactional
    public void dispatchPending() {
        CarrierWhatsAppDispatchRepository repository = dispatches.orElse(null);
        if (repository == null) {
            return;
        }
        List<CarrierWhatsAppDispatch> pending = repository
                .findAllByStatusInAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
                        List.of(CarrierWhatsAppDispatchStatus.PENDING,
                                CarrierWhatsAppDispatchStatus.FAILED),
                        clock.instant(), PageRequest.of(0, 20));
        pending.stream().filter(CarrierWhatsAppDispatch::mayAttempt)
                .forEach(dispatch -> deliver(repository, dispatch));
    }

    private void deliver(CarrierWhatsAppDispatchRepository repository,
            CarrierWhatsAppDispatch dispatch) {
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
        repository.save(dispatch);
    }
}
