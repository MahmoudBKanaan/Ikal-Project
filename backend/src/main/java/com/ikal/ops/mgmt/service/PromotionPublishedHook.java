package com.ikal.ops.mgmt.service;

import com.ikal.ops.mgmt.event.PromotionPublished;

@FunctionalInterface
public interface PromotionPublishedHook {
    PromotionPublishedHook NONE = event -> { };
    void onPublished(PromotionPublished event);
}
