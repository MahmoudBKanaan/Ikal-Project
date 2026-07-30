package com.ikal.ops.order.service;

import com.ikal.ops.menu.dto.ModifierValidationResult;
import com.ikal.ops.menu.dto.ValidatedModifier;
import com.ikal.ops.menu.service.ModifierValidationService;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import com.ikal.ops.security.CurrentUser;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** SKB order rule: modifier selections are authoritatively revalidated by the backend. */
@Service
public class DefaultOrderModifierSelectionValidator
        implements OrderModifierSelectionValidator {
    private final ModifierValidationService modifierValidationService;

    public DefaultOrderModifierSelectionValidator(
            ModifierValidationService modifierValidationService) {
        this.modifierValidationService = Objects.requireNonNull(
                modifierValidationService, "modifierValidationService is required");
    }

    @Override
    @Transactional(readOnly = true)
    public List<ModifierValidationResult> validate(
            CreateOrderCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        Objects.requireNonNull(user, "user is required");

        List<ModifierValidationResult> results = new ArrayList<>(command.items().size());
        for (CreateOrderItemCommand item : command.items()) {
            ModifierValidationResult result = modifierValidationService.validateSelections(
                    item.menuItemId(), item.modifierIds(), user);
            ModifierValidationResult requiredResult = Objects.requireNonNull(
                    result, "modifier validation result is required");
            validateResultConsistency(item, requiredResult);
            results.add(requiredResult);
        }
        return List.copyOf(results);
    }

    private static void validateResultConsistency(
            CreateOrderItemCommand requested,
            ModifierValidationResult result) {
        List<ValidatedModifier> validated = result.modifiers();
        if (validated == null || validated.size() != requested.modifierIds().size()
                || result.totalPriceDelta() == null) {
            throw inconsistentResult();
        }

        BigDecimal calculatedTotal = BigDecimal.ZERO;
        for (int index = 0; index < validated.size(); index++) {
            ValidatedModifier modifier = validated.get(index);
            if (modifier == null
                    || !requested.modifierIds().get(index).equals(modifier.modifierId())
                    || modifier.modifierGroupId() == null
                    || modifier.nameEn() == null || modifier.nameEn().isBlank()
                    || modifier.nameAr() == null || modifier.nameAr().isBlank()
                    || modifier.priceDelta() == null) {
                throw inconsistentResult();
            }
            calculatedTotal = calculatedTotal.add(modifier.priceDelta());
        }
        if (calculatedTotal.compareTo(result.totalPriceDelta()) != 0) {
            throw inconsistentResult();
        }
    }

    private static IllegalStateException inconsistentResult() {
        return new IllegalStateException("modifier validation result is inconsistent");
    }
}
