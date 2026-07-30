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
class CustomerCommentTest {

    @Test
    void createsPendingArabicCommentForMenuItemOrderOrBoth() {
        UUID customerId = UUID.randomUUID();
        UUID menuItemId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        CustomerComment comment = new CustomerComment(
                customerId, menuItemId, orderId, " تعليق عربي مفيد ");

        assertThat(comment.getCustomerId()).isEqualTo(customerId);
        assertThat(comment.getMenuItemId()).isEqualTo(menuItemId);
        assertThat(comment.getOrderId()).isEqualTo(orderId);
        assertThat(comment.getBody()).isEqualTo(" تعليق عربي مفيد ");
        assertThat(comment.getStatus()).isEqualTo(CommentStatus.PENDING_MODERATION);
        assertThat(comment.belongsToCustomer(customerId)).isTrue();
        assertThat(new CustomerComment(customerId, menuItemId, null, "Item")).isNotNull();
        assertThat(new CustomerComment(customerId, null, orderId, "Order")).isNotNull();
    }

    @Test
    void requiresAtLeastOneImmutableCommentTarget() {
        assertThatThrownBy(() -> new CustomerComment(
                        UUID.randomUUID(), null, null, "No target"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("menuItemId or orderId is required");
    }

    @Test
    void rejectsMissingOversizedControlAndExecutableBodies() {
        assertThatThrownBy(() -> comment(" "))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("body is required");
        assertThatThrownBy(() -> comment("C".repeat(4001)))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("body is invalid");
        assertThatThrownBy(() -> comment("bad\ncomment"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("body is invalid");
        assertThatThrownBy(() -> comment("<script>alert(1)</script>"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("body is invalid");
    }

    @Test
    void controlsModerationLifecycle() {
        CustomerComment comment = comment("Useful");
        comment.approve();
        comment.hide();
        comment.approve();
        assertThat(comment.getStatus()).isEqualTo(CommentStatus.APPROVED);
        assertThatThrownBy(comment::reject)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Comment cannot transition from APPROVED to REJECTED");
    }

    @Test
    void rejectedCommentCanBeEditedAndResubmittedAtomically() {
        CustomerComment comment = comment("Old");
        comment.reject();
        comment.updateBody("Updated");
        assertThat(comment.getBody()).isEqualTo("Updated");
        assertThat(comment.getStatus()).isEqualTo(CommentStatus.PENDING_MODERATION);

        assertThatThrownBy(() -> comment.updateBody("<iframe src=evil></iframe>"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(comment.getBody()).isEqualTo("Updated");
    }

    @Test
    void approvedCommentCannotBeEdited() {
        CustomerComment comment = comment("Approved");
        comment.approve();
        assertThatThrownBy(() -> comment.updateBody("Changed"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("only pending or rejected comments can be edited");
    }

    @Test
    void rejectedCommentMustBeEditedBeforeApprovalOrHiding() {
        CustomerComment comment = comment("Rejected");
        comment.reject();

        assertThatThrownBy(comment::approve)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Comment cannot transition from REJECTED to APPROVED");
        assertThatThrownBy(comment::hide)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Comment cannot transition from REJECTED to HIDDEN");
        assertThat(comment.getStatus()).isEqualTo(CommentStatus.REJECTED);
        assertThat(comment.getBody()).isEqualTo("Rejected");
    }

    @Test
    void definesModerationStatusesAndSkbJpaMapping() throws Exception {
        assertThat(CommentStatus.values()).extracting(Enum::name).containsExactly(
                "PENDING_MODERATION", "APPROVED", "REJECTED", "HIDDEN");
        assertThat(CustomerComment.class.getSuperclass()).isEqualTo(BaseEntity.class);
        assertThat(CustomerComment.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(CustomerComment.class.getAnnotation(Table.class).name())
                .isEqualTo("customer_comments");
        Constructor<CustomerComment> constructor = CustomerComment.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();
        assertColumn("customerId", "customer_id", false);
        assertColumn("menuItemId", "menu_item_id", true);
        assertColumn("orderId", "order_id", true);
        assertColumn("body", "body", false);
        assertColumn("status", "status", false);
        assertThat(field("status").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
    }

    private static CustomerComment comment(String body) {
        return new CustomerComment(
                UUID.randomUUID(), UUID.randomUUID(), null, body);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return CustomerComment.class.getDeclaredField(name);
    }

    private static void assertColumn(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
