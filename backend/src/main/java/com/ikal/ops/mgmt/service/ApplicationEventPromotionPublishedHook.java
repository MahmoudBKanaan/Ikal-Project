package com.ikal.ops.mgmt.service;

import com.ikal.ops.mgmt.event.PromotionPublished;
import java.util.Objects;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
public class ApplicationEventPromotionPublishedHook implements PromotionPublishedHook {
    private final ApplicationEventPublisher publisher;
    public ApplicationEventPromotionPublishedHook(ApplicationEventPublisher publisher) {
        this.publisher = Objects.requireNonNull(publisher);
    }
    @Override public void onPublished(PromotionPublished event) { publisher.publishEvent(event); }
}
