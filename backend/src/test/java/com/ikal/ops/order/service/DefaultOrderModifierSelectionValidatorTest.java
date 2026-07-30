package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.ikal.ops.menu.dto.ModifierValidationResult;
import com.ikal.ops.menu.dto.ValidatedModifier;
import com.ikal.ops.menu.service.ModifierValidationService;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import com.ikal.ops.security.CurrentUser;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultOrderModifierSelectionValidatorTest {
    @Mock private ModifierValidationService modifierValidationService;

    private OrderModifierSelectionValidator validator;
    private CurrentUser user;

    @BeforeEach
    void setUp() {
        validator = new DefaultOrderModifierSelectionValidator(modifierValidationService);
        user = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "order-customer",
                Set.of("menu.read"), Set.of());
    }

    @Test
    void validatesEveryOrderLineAndReturnsTrustedResultsInLineOrder() {
        UUID firstItemId = UUID.randomUUID();
        UUID secondItemId = UUID.randomUUID();
        UUID firstModifierId = UUID.randomUUID();
        UUID secondModifierId = UUID.randomUUID();
        ModifierValidationResult first = result(firstModifierId, "2.5000");
        ModifierValidationResult second = result(secondModifierId, "1.0000");
        when(modifierValidationService.validateSelections(
                firstItemId, List.of(firstModifierId), user)).thenReturn(first);
        when(modifierValidationService.validateSelections(
                secondItemId, List.of(secondModifierId), user)).thenReturn(second);

        List<ModifierValidationResult> results = validator.validate(command(
                item(firstItemId, List.of(firstModifierId)),
                item(secondItemId, List.of(secondModifierId))), user);

        assertThat(results).containsExactly(first, second);
        assertThat(results.get(0).totalPriceDelta()).isEqualByComparingTo("2.5000");
    }

    @Test
    void validatesEmptySelectionsSoRequiredGroupRulesCannotBeBypassed() {
        UUID itemId = UUID.randomUUID();
        when(modifierValidationService.validateSelections(itemId, List.of(), user))
                .thenReturn(new ModifierValidationResult(List.of(), BigDecimal.ZERO));

        validator.validate(command(item(itemId, List.of())), user);

        verify(modifierValidationService).validateSelections(itemId, List.of(), user);
    }

    @Test
    void propagatesAuthoritativeModifierValidationFailureAndStopsProcessing() {
        UUID invalidItemId = UUID.randomUUID();
        UUID laterItemId = UUID.randomUUID();
        when(modifierValidationService.validateSelections(invalidItemId, List.of(), user))
                .thenThrow(new IllegalArgumentException(
                        "Modifier group minimum selections not met"));

        assertThatThrownBy(() -> validator.validate(command(
                item(invalidItemId, List.of()), item(laterItemId, List.of())), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Modifier group minimum selections not met");
        verify(modifierValidationService).validateSelections(invalidItemId, List.of(), user);
        verifyNoMoreInteractions(modifierValidationService);
    }

    @Test
    void validatesSeparateLinesOfSameItemIndependently() {
        UUID itemId = UUID.randomUUID();
        UUID firstModifier = UUID.randomUUID();
        UUID secondModifier = UUID.randomUUID();
        when(modifierValidationService.validateSelections(
                itemId, List.of(firstModifier), user)).thenReturn(result(firstModifier, "1.0000"));
        when(modifierValidationService.validateSelections(
                itemId, List.of(secondModifier), user)).thenReturn(result(secondModifier, "2.0000"));

        List<ModifierValidationResult> results = validator.validate(command(
                item(itemId, List.of(firstModifier)),
                item(itemId, List.of(secondModifier))), user);

        assertThat(results).extracting(ModifierValidationResult::totalPriceDelta)
                .containsExactly(new BigDecimal("1.0000"), new BigDecimal("2.0000"));
    }

    @Test
    void rejectsValidatedModifierThatDoesNotMatchRequestedModifier() {
        UUID itemId = UUID.randomUUID();
        UUID requestedModifier = UUID.randomUUID();
        UUID differentModifier = UUID.randomUUID();
        when(modifierValidationService.validateSelections(
                itemId, List.of(requestedModifier), user))
                .thenReturn(result(differentModifier, "1.0000"));

        assertInconsistent(() -> validator.validate(command(
                item(itemId, List.of(requestedModifier))), user));
    }

    @Test
    void rejectsMissingOrInjectedValidatedModifiers() {
        UUID itemId = UUID.randomUUID();
        UUID requestedModifier = UUID.randomUUID();
        when(modifierValidationService.validateSelections(
                itemId, List.of(requestedModifier), user))
                .thenReturn(new ModifierValidationResult(List.of(), BigDecimal.ZERO));

        assertInconsistent(() -> validator.validate(command(
                item(itemId, List.of(requestedModifier))), user));

        UUID itemWithoutSelections = UUID.randomUUID();
        when(modifierValidationService.validateSelections(
                itemWithoutSelections, List.of(), user))
                .thenReturn(result(UUID.randomUUID(), "1.0000"));

        assertInconsistent(() -> validator.validate(command(
                item(itemWithoutSelections, List.of())), user));
    }

    @Test
    void rejectsInconsistentServerTotal() {
        UUID secondItemId = UUID.randomUUID();
        UUID secondModifierId = UUID.randomUUID();
        ModifierValidationResult inconsistentTotal = new ModifierValidationResult(
                result(secondModifierId, "2.0000").modifiers(), new BigDecimal("9.0000"));
        when(modifierValidationService.validateSelections(
                secondItemId, List.of(secondModifierId), user)).thenReturn(inconsistentTotal);

        assertInconsistent(() -> validator.validate(command(
                item(secondItemId, List.of(secondModifierId))), user));
    }

    @Test
    void rejectsMissingValidationContextOrUnexpectedNullResult() {
        CreateOrderCommand command = command(item(UUID.randomUUID(), List.of()));
        assertThatThrownBy(() -> validator.validate(null, user))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("command is required");
        assertThatThrownBy(() -> validator.validate(command, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("user is required");

        UUID itemId = command.items().get(0).menuItemId();
        when(modifierValidationService.validateSelections(itemId, List.of(), user))
                .thenReturn(null);
        assertThatThrownBy(() -> validator.validate(command, user))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("modifier validation result is required");
    }

    private static void assertInconsistent(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("modifier validation result is inconsistent");
    }

    private static ModifierValidationResult result(UUID modifierId, String delta) {
        BigDecimal priceDelta = new BigDecimal(delta);
        return new ModifierValidationResult(List.of(new ValidatedModifier(
                modifierId, UUID.randomUUID(), "Modifier", "إضافة", priceDelta)), priceDelta);
    }

    private static CreateOrderItemCommand item(UUID itemId, List<UUID> modifierIds) {
        return new CreateOrderItemCommand(itemId, 1, modifierIds, List.of());
    }

    private static CreateOrderCommand command(CreateOrderItemCommand... items) {
        return new CreateOrderCommand(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                null, "ORDER-" + UUID.randomUUID(), OrderType.PICKUP, null, List.of(items));
    }
}
