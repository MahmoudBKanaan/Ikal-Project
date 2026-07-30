package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.ikal.ops.menu.domain.SpecificationType;
import com.ikal.ops.menu.dto.ItemSpecificationValidationResult;
import com.ikal.ops.menu.dto.ValidatedSpecificationOption;
import com.ikal.ops.menu.service.ItemSpecificationValidationService;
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
class DefaultOrderItemSpecificationValidatorTest {
    @Mock private ItemSpecificationValidationService specificationValidationService;

    private OrderItemSpecificationValidator validator;
    private CurrentUser user;

    @BeforeEach
    void setUp() {
        validator = new DefaultOrderItemSpecificationValidator(specificationValidationService);
        user = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "order-customer",
                Set.of("menu.read"), Set.of());
    }

    @Test
    void validatesEveryOrderLineAndReturnsTrustedResultsInLineOrder() {
        UUID firstItemId = UUID.randomUUID();
        UUID secondItemId = UUID.randomUUID();
        UUID firstOptionId = UUID.randomUUID();
        UUID secondOptionId = UUID.randomUUID();
        ItemSpecificationValidationResult first = result(firstOptionId, "5.0000");
        ItemSpecificationValidationResult second = result(secondOptionId, "2.5000");
        when(specificationValidationService.validateSelections(
                firstItemId, List.of(firstOptionId), user)).thenReturn(first);
        when(specificationValidationService.validateSelections(
                secondItemId, List.of(secondOptionId), user)).thenReturn(second);

        List<ItemSpecificationValidationResult> results = validator.validate(command(
                item(firstItemId, List.of(firstOptionId)),
                item(secondItemId, List.of(secondOptionId))), user);

        assertThat(results).containsExactly(first, second);
        assertThat(results.get(0).options().get(0).optionId()).isEqualTo(firstOptionId);
        assertThat(results.get(0).totalPriceDelta()).isEqualByComparingTo("5.0000");
    }

    @Test
    void validatesEmptySelectionsSoRequiredSpecificationsCannotBeBypassed() {
        UUID itemId = UUID.randomUUID();
        when(specificationValidationService.validateSelections(itemId, List.of(), user))
                .thenReturn(new ItemSpecificationValidationResult(List.of(), BigDecimal.ZERO));

        validator.validate(command(item(itemId, List.of())), user);

        verify(specificationValidationService).validateSelections(itemId, List.of(), user);
    }

    @Test
    void propagatesAuthoritativeSpecificationFailureAndStopsProcessing() {
        UUID invalidItemId = UUID.randomUUID();
        UUID laterItemId = UUID.randomUUID();
        when(specificationValidationService.validateSelections(invalidItemId, List.of(), user))
                .thenThrow(new IllegalArgumentException(
                        "Required item specification option is missing"));

        assertThatThrownBy(() -> validator.validate(command(
                item(invalidItemId, List.of()), item(laterItemId, List.of())), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Required item specification option is missing");
        verify(specificationValidationService)
                .validateSelections(invalidItemId, List.of(), user);
        verifyNoMoreInteractions(specificationValidationService);
    }

    @Test
    void validatesSeparateLinesOfSameItemIndependently() {
        UUID itemId = UUID.randomUUID();
        UUID firstOption = UUID.randomUUID();
        UUID secondOption = UUID.randomUUID();
        when(specificationValidationService.validateSelections(
                itemId, List.of(firstOption), user)).thenReturn(result(firstOption, "1.0000"));
        when(specificationValidationService.validateSelections(
                itemId, List.of(secondOption), user)).thenReturn(result(secondOption, "3.0000"));

        List<ItemSpecificationValidationResult> results = validator.validate(command(
                item(itemId, List.of(firstOption)),
                item(itemId, List.of(secondOption))), user);

        assertThat(results).extracting(ItemSpecificationValidationResult::totalPriceDelta)
                .containsExactly(new BigDecimal("1.0000"), new BigDecimal("3.0000"));
    }

    @Test
    void rejectsValidatedOptionThatDoesNotMatchRequestedOption() {
        UUID itemId = UUID.randomUUID();
        UUID requestedOption = UUID.randomUUID();
        when(specificationValidationService.validateSelections(
                itemId, List.of(requestedOption), user))
                .thenReturn(result(UUID.randomUUID(), "1.0000"));

        assertInconsistent(() -> validator.validate(command(
                item(itemId, List.of(requestedOption))), user));
    }

    @Test
    void rejectsMissingOrInjectedValidatedOptions() {
        UUID itemId = UUID.randomUUID();
        UUID requestedOption = UUID.randomUUID();
        when(specificationValidationService.validateSelections(
                itemId, List.of(requestedOption), user))
                .thenReturn(new ItemSpecificationValidationResult(List.of(), BigDecimal.ZERO));

        assertInconsistent(() -> validator.validate(command(
                item(itemId, List.of(requestedOption))), user));

        UUID itemWithoutSelections = UUID.randomUUID();
        when(specificationValidationService.validateSelections(
                itemWithoutSelections, List.of(), user))
                .thenReturn(result(UUID.randomUUID(), "1.0000"));

        assertInconsistent(() -> validator.validate(command(
                item(itemWithoutSelections, List.of())), user));
    }

    @Test
    void rejectsTwoOptionsForSameSpecification() {
        UUID itemId = UUID.randomUUID();
        UUID firstOptionId = UUID.randomUUID();
        UUID secondOptionId = UUID.randomUUID();
        UUID specificationId = UUID.randomUUID();
        ValidatedSpecificationOption first = option(specificationId, firstOptionId, "1.0000");
        ValidatedSpecificationOption second = option(specificationId, secondOptionId, "2.0000");
        when(specificationValidationService.validateSelections(
                itemId, List.of(firstOptionId, secondOptionId), user))
                .thenReturn(new ItemSpecificationValidationResult(
                        List.of(first, second), new BigDecimal("3.0000")));

        assertInconsistent(() -> validator.validate(command(
                item(itemId, List.of(firstOptionId, secondOptionId))), user));
    }

    @Test
    void rejectsInconsistentServerTotal() {
        UUID secondItemId = UUID.randomUUID();
        UUID secondOptionId = UUID.randomUUID();
        ItemSpecificationValidationResult inconsistentTotal =
                new ItemSpecificationValidationResult(
                        result(secondOptionId, "2.0000").options(), new BigDecimal("9.0000"));
        when(specificationValidationService.validateSelections(
                secondItemId, List.of(secondOptionId), user)).thenReturn(inconsistentTotal);

        assertInconsistent(() -> validator.validate(command(
                item(secondItemId, List.of(secondOptionId))), user));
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
        when(specificationValidationService.validateSelections(itemId, List.of(), user))
                .thenReturn(null);
        assertThatThrownBy(() -> validator.validate(command, user))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("specification validation result is required");
    }

    private static void assertInconsistent(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("specification validation result is inconsistent");
    }

    private static ValidatedSpecificationOption option(
            UUID specificationId, UUID optionId, String delta) {
        return new ValidatedSpecificationOption(
                specificationId, SpecificationType.SIZE, "Size", "الحجم", optionId,
                "Option", "الخيار", new BigDecimal(delta));
    }

    private static ItemSpecificationValidationResult result(UUID optionId, String delta) {
        BigDecimal priceDelta = new BigDecimal(delta);
        return new ItemSpecificationValidationResult(List.of(new ValidatedSpecificationOption(
                UUID.randomUUID(), SpecificationType.SIZE, "Size", "الحجم", optionId,
                "Option", "الخيار", priceDelta)), priceDelta);
    }

    private static CreateOrderItemCommand item(UUID itemId, List<UUID> optionIds) {
        return new CreateOrderItemCommand(itemId, 1, List.of(), optionIds);
    }

    private static CreateOrderCommand command(CreateOrderItemCommand... items) {
        return new CreateOrderCommand(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                null, "ORDER-" + UUID.randomUUID(), OrderType.PICKUP, null, List.of(items));
    }
}
