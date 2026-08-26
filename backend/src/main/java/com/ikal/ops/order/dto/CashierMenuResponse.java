package com.ikal.ops.order.dto;

import com.ikal.ops.menu.domain.SpecificationType;
import java.util.List;
import java.util.UUID;

public record CashierMenuResponse(
        UUID brandId,
        UUID outletId,
        UUID salesChannelId,
        List<Category> categories,
        List<Item> items) {

    public record Category(UUID id, String name, String iconUrl, Integer sortOrder) {
    }

    public record Item(
            UUID id,
            UUID categoryId,
            String name,
            String description,
            String imageUrl,
            String price,
            String currency,
            List<ModifierGroup> modifierGroups,
            List<Specification> specifications) {
    }

    public record ModifierGroup(
            UUID id,
            String name,
            boolean required,
            int minSelections,
            int maxSelections,
            List<Modifier> modifiers) {
    }

    public record Modifier(UUID id, String name, String priceDelta) {
    }

    public record Specification(
            UUID id,
            String name,
            SpecificationType type,
            boolean required,
            int minSelections,
            int maxSelections,
            List<SpecificationOption> options) {
    }

    public record SpecificationOption(
            UUID id, String name, String priceDelta, boolean defaultOption) {
    }
}
