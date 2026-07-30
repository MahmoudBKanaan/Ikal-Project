package com.ikal.ops.platformorder.mapper;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import com.ikal.ops.platformorder.dto.ExternalOrderCommand;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Maps normalized external JSON selections; monetary fields are intentionally never mapped. */
@Component
public class JsonPlatformPayloadToOrderCommandMapper implements PlatformPayloadToOrderCommandMapper {
    private final ObjectMapper objectMapper;

    public JsonPlatformPayloadToOrderCommandMapper(ObjectMapper objectMapper) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper is required");
    }

    @Override
    public CreateOrderCommand map(ExternalOrderCommand external) {
        Objects.requireNonNull(external, "external is required");
        try {
            JsonNode root = objectMapper.readTree(external.rawPayloadJson());
            UUID brandId = uuid(root, "brandId", true);
            UUID outletId = uuid(root, "outletId", false);
            OrderType orderType = OrderType.valueOf(text(root, "orderType", true)
                    .toUpperCase(Locale.ROOT));
            String note = safeNote(text(root, "customerNote", false));
            JsonNode itemsNode = root.get("items");
            if (itemsNode == null || !itemsNode.isArray() || itemsNode.isEmpty()) {
                throw new IllegalArgumentException("items are required");
            }
            List<CreateOrderItemCommand> items = new ArrayList<>();
            for (JsonNode item : itemsNode) {
                items.add(new CreateOrderItemCommand(uuid(item, "menuItemId", true),
                        integer(item, "quantity"), uuids(item, "modifierIds"),
                        uuids(item, "specificationOptionIds")));
            }
            return new CreateOrderCommand(brandId, outletId, external.salesChannelId(),
                    external.integrationAccountId(), external.externalOrderId(), orderType, note, items);
        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalArgumentException("platform payload cannot be mapped", exception);
        }
    }

    private static UUID uuid(JsonNode node, String field, boolean required) {
        String value = text(node, field, required);
        if (value == null) return null;
        try { return UUID.fromString(value); }
        catch (IllegalArgumentException exception) { throw new IllegalArgumentException(field + " is invalid"); }
    }

    private static String text(JsonNode node, String field, boolean required) {
        JsonNode value = node == null ? null : node.get(field);
        if (value == null || value.isNull() || !value.isTextual() || value.asText().isBlank()) {
            if (required) throw new IllegalArgumentException(field + " is required");
            return null;
        }
        return value.asText().trim();
    }

    private static int integer(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.canConvertToInt()) throw new IllegalArgumentException(field + " is required");
        return value.intValue();
    }

    private static List<UUID> uuids(JsonNode node, String field) {
        JsonNode values = node.get(field);
        if (values == null || values.isNull()) return List.of();
        if (!values.isArray()) throw new IllegalArgumentException(field + " is invalid");
        List<UUID> result = new ArrayList<>();
        for (JsonNode value : values) {
            try { result.add(UUID.fromString(value.asText())); }
            catch (IllegalArgumentException exception) { throw new IllegalArgumentException(field + " is invalid"); }
        }
        return List.copyOf(result);
    }

    private static String safeNote(String note) {
        if (note == null) return null;
        if (note.codePointCount(0, note.length()) > 1000
                || note.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(note)) {
            throw new IllegalArgumentException("customerNote is invalid");
        }
        return note;
    }
}
