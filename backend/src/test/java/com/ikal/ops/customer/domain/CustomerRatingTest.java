package com.ikal.ops.customer.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class CustomerRatingTest {

    @Test
    void createsPendingArabicOrderOrItemRating() {
        UUID customerId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID menuItemId = UUID.randomUUID();
        CustomerRating rating = new CustomerRating(
                customerId, orderId, menuItemId, 5, " تجربة ممتازة وطعام لذيذ ");

        assertThat(rating.getCustomerId()).isEqualTo(customerId);
        assertThat(rating.getOrderId()).isEqualTo(orderId);
        assertThat(rating.getMenuItemId()).isEqualTo(menuItemId);
        assertThat(rating.getRating()).isEqualTo(5);
        assertThat(rating.getComment()).isEqualTo("تجربة ممتازة وطعام لذيذ");
        assertThat(rating.getStatus()).isEqualTo(RatingStatus.PENDING_MODERATION);
        assertThat(rating.belongsToCustomer(customerId)).isTrue();
    }

    @Test
    void supportsRatingWithoutMenuItemAndOptionalComment() {
        CustomerRating rating = new CustomerRating(
                UUID.randomUUID(), UUID.randomUUID(), null, 4, " ");
        assertThat(rating.getMenuItemId()).isNull();
        assertThat(rating.getComment()).isNull();
        assertThat(rating.getStatus()).isEqualTo(RatingStatus.APPROVED);
    }

    @Test
    void acceptsStarOnlyRatingAutomatically() {
        CustomerRating rating = rating(5, null);
        assertThat(rating.getComment()).isNull();
        assertThat(rating.getStatus()).isEqualTo(RatingStatus.APPROVED);
    }

    @Test
    void removingCommentFromPendingRatingApprovesItAutomatically() {
        CustomerRating rating = rating(3, "Needs review");
        assertThat(rating.getStatus()).isEqualTo(RatingStatus.PENDING_MODERATION);

        rating.update(4, "  ");

        assertThat(rating.getRating()).isEqualTo(4);
        assertThat(rating.getComment()).isNull();
        assertThat(rating.getStatus()).isEqualTo(RatingStatus.APPROVED);
    }

    @Test
    void removingCommentFromRejectedRatingApprovesItAutomatically() {
        CustomerRating rating = rating(2, "Old");
        rating.reject();

        rating.update(5, null);

        assertThat(rating.getComment()).isNull();
        assertThat(rating.getStatus()).isEqualTo(RatingStatus.APPROVED);
    }

    @Test
    void enforcesRatingBoundsAndSafeComment() {
        assertThatThrownBy(() -> rating(0, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("rating must be between 1 and 5");
        assertThatThrownBy(() -> rating(6, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("rating must be between 1 and 5");
        assertThatThrownBy(() -> rating(5, "<script>alert(1)</script>"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("comment is invalid");
        assertThatThrownBy(() -> rating(5, "C".repeat(4001)))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("comment is invalid");
    }

    @Test
    void controlsModerationLifecycleAndPublicVisibilityState() {
        CustomerRating rating = rating(5, "Excellent");
        rating.approve();
        assertThat(rating.getStatus()).isEqualTo(RatingStatus.APPROVED);
        rating.hide();
        assertThat(rating.getStatus()).isEqualTo(RatingStatus.HIDDEN);
        rating.approve();
        assertThat(rating.getStatus()).isEqualTo(RatingStatus.APPROVED);
        assertThatThrownBy(rating::reject)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Rating cannot transition from APPROVED to REJECTED");
    }

    @Test
    void rejectedRatingCanBeEditedAndReturnsToModerationAtomically() {
        CustomerRating rating = rating(2, "Old");
        rating.reject();

        rating.update(4, "Updated review");
        assertThat(rating.getRating()).isEqualTo(4);
        assertThat(rating.getComment()).isEqualTo("Updated review");
        assertThat(rating.getStatus()).isEqualTo(RatingStatus.PENDING_MODERATION);

        assertThatThrownBy(() -> rating.update(6, "Invalid"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(rating.getRating()).isEqualTo(4);
        assertThat(rating.getComment()).isEqualTo("Updated review");
    }

    @Test
    void approvedRatingCannotBeEdited() {
        CustomerRating rating = rating(5, "Approved");
        rating.approve();
        assertThatThrownBy(() -> rating.update(3, "Changed"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("only pending or rejected ratings can be edited");
    }

    @Test
    void definesModerationStatusesAndSkbJpaMapping() throws Exception {
        assertThat(RatingStatus.values()).extracting(Enum::name).containsExactly(
                "PENDING_MODERATION", "APPROVED", "REJECTED", "HIDDEN");
        assertThat(CustomerRating.class.getSuperclass()).isEqualTo(BaseEntity.class);
        assertThat(CustomerRating.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(CustomerRating.class.getAnnotation(Table.class).name())
                .isEqualTo("customer_ratings");
        Constructor<CustomerRating> constructor = CustomerRating.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();
        assertColumn("customerId", "customer_id", false);
        assertColumn("orderId", "order_id", false);
        assertColumn("menuItemId", "menu_item_id", true);
        assertColumn("rating", "rating", false);
        assertColumn("comment", "comment", true);
        assertColumn("status", "status", false);
        assertThat(field("status").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
    }

    private static CustomerRating rating(Integer score, String comment) {
        return new CustomerRating(
                UUID.randomUUID(), UUID.randomUUID(), null, score, comment);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return CustomerRating.class.getDeclaredField(name);
    }

    private static void assertColumn(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
