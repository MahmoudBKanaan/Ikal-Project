package com.ikal.ops.order.service;

import com.ikal.ops.menu.dto.ItemSpecificationValidationResult;
import com.ikal.ops.menu.dto.ValidatedSpecificationOption;
import com.ikal.ops.menu.service.ItemSpecificationValidationService;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import com.ikal.ops.security.CurrentUser;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** SKB order rule: item specifications are authoritatively revalidated by the backend. */
@Service
public class DefaultOrderItemSpecificationValidator
        implements OrderItemSpecificationValidator {
    private final ItemSpecificationValidationService specificationValidationService;

    public DefaultOrderItemSpecificationValidator(
            ItemSpecificationValidationService specificationValidationService) {
        this.specificationValidationService = Objects.requireNonNull(
                specificationValidationService, "specificationValidationService is required");
    }

    @Override
    @Transactional(readOnly = true)
    public List<ItemSpecificationValidationResult> validate(
            CreateOrderCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        Objects.requireNonNull(user, "user is required");

        List<ItemSpecificationValidationResult> results =
                new ArrayList<>(command.items().size());
        for (CreateOrderItemCommand item : command.items()) {
            ItemSpecificationValidationResult result =
                    specificationValidationService.validateSelections(
                            item.menuItemId(), item.specificationOptionIds(), user);
            ItemSpecificationValidationResult requiredResult = Objects.requireNonNull(
                    result, "specification validation result is required");
            validateResultConsistency(item, requiredResult);
            results.add(requiredResult);
        }
        return List.copyOf(results);
    }

    private static void validateResultConsistency(
            CreateOrderItemCommand requested,
            ItemSpecificationValidationResult result) {
        List<ValidatedSpecificationOption> validated = result.options();
        if (validated == null
                || validated.size() != requested.specificationOptionIds().size()
                || result.totalPriceDelta() == null) {
            throw inconsistentResult();
        }

        Set<UUID> specificationIds = new HashSet<>();
        BigDecimal calculatedTotal = BigDecimal.ZERO;
        for (int index = 0; index < validated.size(); index++) {
            ValidatedSpecificationOption option = validated.get(index);
            if (option == null
                    || !requested.specificationOptionIds().get(index).equals(option.optionId())
                    || option.specificationId() == null
                    || !specificationIds.add(option.specificationId())
                    || option.specificationType() == null
                    || option.specificationNameEn() == null || option.specificationNameEn().isBlank()
                    || option.specificationNameAr() == null || option.specificationNameAr().isBlank()
                    || option.optionNameEn() == null || option.optionNameEn().isBlank()
                    || option.optionNameAr() == null || option.optionNameAr().isBlank()
                    || option.priceDelta() == null) {
                throw inconsistentResult();
            }
            calculatedTotal = calculatedTotal.add(option.priceDelta());
        }
        if (calculatedTotal.compareTo(result.totalPriceDelta()) != 0) {
            throw inconsistentResult();
        }
    }

    private static IllegalStateException inconsistentResult() {
        return new IllegalStateException("specification validation result is inconsistent");
    }
}
