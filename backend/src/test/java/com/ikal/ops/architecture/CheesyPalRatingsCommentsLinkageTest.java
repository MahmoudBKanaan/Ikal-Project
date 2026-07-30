package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.customer.domain.CommentStatus;
import com.ikal.ops.customer.domain.CustomerComment;
import com.ikal.ops.customer.domain.CustomerRating;
import com.ikal.ops.customer.domain.RatingStatus;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CheesyPalRatingsCommentsLinkageTest {
    private static final Path MIGRATION = Path.of(
            "src", "main", "resources", "db", "migration",
            "V87__create_customer_ratings_and_comments.sql");

    @Test
    void linksRatingToCustomerCompletedOrderAndCheesyPalMenuItem() {
        UUID customerId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID menuItemId = UUID.randomUUID();
        CustomerRating rating = new CustomerRating(
                customerId, orderId, menuItemId, 5, "Excellent burger");

        assertThat(rating.getCustomerId()).isEqualTo(customerId);
        assertThat(rating.getOrderId()).isEqualTo(orderId);
        assertThat(rating.getMenuItemId()).isEqualTo(menuItemId);
        assertThat(rating.getRating()).isEqualTo(5);
        assertThat(rating.getComment()).isEqualTo("Excellent burger");
        assertThat(rating.getStatus()).isEqualTo(RatingStatus.PENDING_MODERATION);

        rating.approve();
        assertThat(rating.getStatus()).isEqualTo(RatingStatus.APPROVED);
    }

    @Test
    void linksModeratedCommentToCustomerAndCheesyPalMenuItem() {
        UUID customerId = UUID.randomUUID();
        UUID menuItemId = UUID.randomUUID();
        CustomerComment comment = new CustomerComment(
                customerId,
                menuItemId,
                null,
                "  \u0627\u0644\u0628\u0631\u063a\u0631 \u0644\u0630\u064a\u0630  ");

        assertThat(comment.getCustomerId()).isEqualTo(customerId);
        assertThat(comment.getMenuItemId()).isEqualTo(menuItemId);
        assertThat(comment.getOrderId()).isNull();
        assertThat(comment.getBody()).isEqualTo("  \u0627\u0644\u0628\u0631\u063a\u0631 \u0644\u0630\u064a\u0630  ");
        assertThat(comment.getStatus()).isEqualTo(CommentStatus.PENDING_MODERATION);

        comment.hide();
        assertThat(comment.getStatus()).isEqualTo(CommentStatus.HIDDEN);
    }

    @Test
    void validatesRatingRangeAndCommentLinkage() {
        UUID id = UUID.randomUUID();

        assertThatThrownBy(() -> new CustomerRating(id, id, id, 6, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("rating must be between 1 and 5");
        assertThatThrownBy(() -> new CustomerComment(id, null, null, "Comment"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("menuItemId or orderId is required");
    }

    @Test
    void migrationEnforcesLinkageModerationAndDuplicateAbuseProtection() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("CREATE TABLE customer_ratings")
                .contains("customer_id UUID NOT NULL REFERENCES customers(id)")
                .contains("menu_item_id UUID REFERENCES menu_items(id)")
                .contains("ck_customer_ratings_value")
                .contains("PENDING_MODERATION")
                .contains("uq_customer_ratings_customer_order_item")
                .contains("CREATE TABLE customer_comments")
                .contains("ck_customer_comments_target")
                .contains("ck_customer_comments_body_not_blank");
    }

    @Test
    void productionFeedbackModelRemainsBrandNeutral() throws Exception {
        String ratingSource = Files.readString(Path.of(
                "src", "main", "java", "com", "ikal", "ops", "customer", "domain",
                "CustomerRating.java"));
        String commentSource = Files.readString(Path.of(
                "src", "main", "java", "com", "ikal", "ops", "customer", "domain",
                "CustomerComment.java"));

        assertThat(ratingSource).doesNotContain("CHEESYPAL").doesNotContain("CheesyPal");
        assertThat(commentSource).doesNotContain("CHEESYPAL").doesNotContain("CheesyPal");
    }
}
