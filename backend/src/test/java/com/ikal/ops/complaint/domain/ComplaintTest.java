package com.ikal.ops.complaint.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ComplaintTest {

    @Test
    void maintainsArabicComplaintSearchKeyWithoutChangingOriginalText() {
        Complaint complaint = new Complaint(null, null, UUID.randomUUID(),
                ComplaintCategory.DELIVERY, "تَأَخُّر الـطَّلَب", "لَمْ يَصِلْ في الوَقْت");

        assertThat(complaint.getSubject()).isEqualTo("تَأَخُّر الـطَّلَب");
        assertThat(complaint.getDescription()).isEqualTo("لَمْ يَصِلْ في الوَقْت");
        assertThat(complaint.getNormalizedSearchText())
                .isEqualTo("تاخر الطلب لم يصل في الوقت");

        complaint.updateDetails(ComplaintCategory.SERVICE,
                "إِجــراء جَديد", "وَصْف مُحَدَّث");
        assertThat(complaint.getNormalizedSearchText())
                .isEqualTo("اجراء جديد وصف محدث")
                .doesNotContain("تاخر الطلب");
    }

    @Test
    void createsOpenArabicCustomerOrGuestComplaint() {
        UUID customerId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        Complaint complaint = new Complaint(
                customerId, orderId, brandId, ComplaintCategory.FOOD_QUALITY,
                " جودة الطلب ", " وصل الطلب بارداً ويحتاج إلى مراجعة ");

        assertThat(complaint.getCustomerId()).isEqualTo(customerId);
        assertThat(complaint.belongsToCustomer(customerId)).isTrue();
        assertThat(complaint.belongsToCustomer(UUID.randomUUID())).isFalse();
        assertThat(complaint.belongsToCustomer(null)).isFalse();
        assertThat(complaint.isGuestComplaint()).isFalse();
        assertThat(complaint.getOrderId()).isEqualTo(orderId);
        assertThat(complaint.isLinkedToOrder(orderId)).isTrue();
        assertThat(complaint.isLinkedToOrder(UUID.randomUUID())).isFalse();
        assertThat(complaint.isLinkedToOrder(null)).isFalse();
        assertThat(complaint.getBrandId()).isEqualTo(brandId);
        assertThat(complaint.belongsToBrand(brandId)).isTrue();
        assertThat(complaint.belongsToBrand(UUID.randomUUID())).isFalse();
        assertThat(complaint.belongsToBrand(null)).isFalse();
        assertThat(complaint.getSubject()).isEqualTo(" جودة الطلب ");
        assertThat(complaint.getDescription())
                .isEqualTo(" وصل الطلب بارداً ويحتاج إلى مراجعة ");
        assertThat(complaint.getStatus()).isEqualTo(ComplaintStatus.OPEN);
        Complaint guestComplaint = new Complaint(
                null, null, brandId, ComplaintCategory.OTHER,
                "Guest complaint", "Public complaint without an account");
        assertThat(guestComplaint.isGuestComplaint()).isTrue();
        assertThat(guestComplaint.belongsToCustomer(customerId)).isFalse();
        assertThat(guestComplaint.isLinkedToOrder(orderId)).isFalse();
    }

    @Test
    void controlsAssignmentResolutionClosureAndReopening() {
        Complaint complaint = complaint();
        UUID assignee = UUID.randomUUID();
        Instant closedAt = Instant.parse("2026-07-14T12:00:00Z");

        complaint.assignTo(assignee);
        complaint.transitionTo(ComplaintStatus.IN_REVIEW, closedAt.minusSeconds(60));
        complaint.transitionTo(ComplaintStatus.RESOLVED, closedAt.minusSeconds(30));
        complaint.transitionTo(ComplaintStatus.CLOSED, closedAt);

        assertThat(complaint.getAssignedTo()).isEqualTo(assignee);
        assertThat(complaint.getStatus()).isEqualTo(ComplaintStatus.CLOSED);
        assertThat(complaint.getClosedAt()).isEqualTo(closedAt);
        assertThatThrownBy(() -> complaint.assignTo(UUID.randomUUID()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> complaint.transitionTo(
                        ComplaintStatus.IN_REVIEW, closedAt.plusSeconds(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Complaint cannot transition from CLOSED to IN_REVIEW");
    }

    @Test
    void supportsWaitingRejectionAndReopenedReviewWithoutPrematureClosureTimestamp() {
        Complaint complaint = complaint();
        Instant now = Instant.parse("2026-07-14T12:00:00Z");

        assertThatThrownBy(() -> complaint.transitionTo(ComplaintStatus.RESOLVED, now))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Complaint cannot transition from OPEN to RESOLVED");
        assertThat(complaint.getStatus()).isEqualTo(ComplaintStatus.OPEN);
        assertThat(complaint.getClosedAt()).isNull();

        complaint.transitionTo(ComplaintStatus.IN_REVIEW, now.plusSeconds(1));
        complaint.transitionTo(ComplaintStatus.WAITING_CUSTOMER, now.plusSeconds(2));
        complaint.transitionTo(ComplaintStatus.REJECTED, now.plusSeconds(3));
        complaint.transitionTo(ComplaintStatus.IN_REVIEW, now.plusSeconds(4));
        complaint.transitionTo(ComplaintStatus.RESOLVED, now.plusSeconds(5));

        assertThat(complaint.getStatus()).isEqualTo(ComplaintStatus.RESOLVED);
        assertThat(complaint.getClosedAt()).isNull();

        complaint.transitionTo(ComplaintStatus.CLOSED, now.plusSeconds(6));
        assertThat(complaint.getClosedAt()).isEqualTo(now.plusSeconds(6));
    }

    @Test
    void missingTransitionTimestampDoesNotPartiallyChangeStatus() {
        Complaint complaint = complaint();

        assertThatThrownBy(() -> complaint.transitionTo(ComplaintStatus.IN_REVIEW, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("occurredAt is required");
        assertThat(complaint.getStatus()).isEqualTo(ComplaintStatus.OPEN);
        assertThat(complaint.getClosedAt()).isNull();
    }

    @Test
    void assignsReassignsAndUnassignsComplaintBeforeClosure() {
        Complaint complaint = complaint();
        UUID firstAssignee = UUID.randomUUID();
        UUID secondAssignee = UUID.randomUUID();

        complaint.assignTo(firstAssignee);
        assertThat(complaint.getAssignedTo()).isEqualTo(firstAssignee);
        complaint.assignTo(secondAssignee);
        assertThat(complaint.getAssignedTo()).isEqualTo(secondAssignee);
        complaint.unassign();
        assertThat(complaint.getAssignedTo()).isNull();

        assertThatThrownBy(() -> complaint.assignTo(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("assigneeId is required");
        assertThat(complaint.getAssignedTo()).isNull();
    }

    @Test
    void closedComplaintPreservesAssigneeAndRejectsAssignmentChanges() {
        Complaint complaint = complaint();
        UUID assignee = UUID.randomUUID();
        complaint.assignTo(assignee);
        complaint.transitionTo(
                ComplaintStatus.CLOSED, Instant.parse("2026-07-14T12:00:00Z"));

        assertThatThrownBy(() -> complaint.assignTo(UUID.randomUUID()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("closed complaint cannot be assigned");
        assertThatThrownBy(complaint::unassign)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("closed complaint cannot be assigned");
        assertThat(complaint.getAssignedTo()).isEqualTo(assignee);
    }

    @Test
    void recordsComplaintCreationTimeAndActorThroughAuditedBaseEntity() throws Exception {
        Complaint complaint = complaint();
        UUID creatorId = UUID.randomUUID();
        Instant before = Instant.now();

        complaint.markCreated(creatorId);

        assertThat(complaint.getCreatedAt()).isBetween(before, Instant.now());
        assertThat(complaint.getUpdatedAt()).isEqualTo(complaint.getCreatedAt());
        assertThat(complaint.getCreatedBy()).isEqualTo(creatorId);
        assertThat(Complaint.class.getMethod("getCreatedAt").getReturnType())
                .isEqualTo(Instant.class);
        Column createdAt = BaseEntity.class.getDeclaredField("createdAt")
                .getAnnotation(Column.class);
        assertThat(createdAt.name()).isEqualTo("created_at");
        assertThat(createdAt.nullable()).isFalse();
        assertThat(createdAt.updatable()).isFalse();
    }

    @Test
    void recordsClosureOnceAndRejectsClosureBeforeCreation() throws Exception {
        Complaint complaint = complaint();
        complaint.markCreated(UUID.randomUUID());
        Instant firstClosure = complaint.getCreatedAt().plusSeconds(60);

        complaint.transitionTo(ComplaintStatus.CLOSED, firstClosure);
        complaint.transitionTo(ComplaintStatus.CLOSED, firstClosure.plusSeconds(60));

        assertThat(complaint.getClosedAt()).isEqualTo(firstClosure);
        Complaint invalid = complaint();
        invalid.markCreated(UUID.randomUUID());
        assertThatThrownBy(() -> invalid.transitionTo(
                        ComplaintStatus.CLOSED, invalid.getCreatedAt().minusSeconds(1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("closedAt cannot be before createdAt");
        assertThat(invalid.getStatus()).isEqualTo(ComplaintStatus.OPEN);
        assertThat(invalid.getClosedAt()).isNull();
        assertThat(field("closedAt").getAnnotation(Column.class).nullable()).isTrue();
    }

    @Test
    void rejectsUnsafeOrIncompleteComplaintContentAtomically() {
        assertThatThrownBy(() -> new Complaint(
                        null, null, null, ComplaintCategory.OTHER, "Subject", "Description"))
                .isInstanceOf(NullPointerException.class).hasMessage("brandId is required");
        assertThatThrownBy(() -> new Complaint(
                        null, null, UUID.randomUUID(), ComplaintCategory.OTHER,
                        " ", "Description"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("subject is required");
        assertThatThrownBy(() -> new Complaint(
                        null, null, UUID.randomUUID(), ComplaintCategory.OTHER,
                        "Subject", "<script>alert(1)</script>"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("description is invalid");

        Complaint complaint = complaint();
        assertThatThrownBy(() -> complaint.updateDetails(
                        ComplaintCategory.SERVICE, "Changed", "D".repeat(4001)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(complaint.getCategory()).isEqualTo(ComplaintCategory.OTHER);
        assertThat(complaint.getSubject()).isEqualTo("Subject");
    }

    @Test
    void validatesComplaintSubjectByUnicodeCodePointAndUpdatesAtomically() {
        String maximumUnicodeSubject = "😀".repeat(255);
        Complaint complaint = new Complaint(
                null, null, UUID.randomUUID(), ComplaintCategory.OTHER,
                maximumUnicodeSubject, "Description");
        assertThat(complaint.getSubject()).isEqualTo(maximumUnicodeSubject);

        assertThatThrownBy(() -> complaint.updateDetails(
                        ComplaintCategory.SERVICE, "😀".repeat(256), "Updated description"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("subject is invalid");
        assertThatThrownBy(() -> complaint.updateDetails(
                        ComplaintCategory.SERVICE, "Unsafe\nsubject", "Updated description"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("subject is invalid");
        assertThatThrownBy(() -> complaint.updateDetails(
                        ComplaintCategory.SERVICE, "<script>x</script>", "Updated description"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("subject is invalid");

        assertThat(complaint.getCategory()).isEqualTo(ComplaintCategory.OTHER);
        assertThat(complaint.getSubject()).isEqualTo(maximumUnicodeSubject);
        assertThat(complaint.getDescription()).isEqualTo("Description");
    }

    @Test
    void validatesArabicComplaintDescriptionByUnicodeCodePointAndUpdatesAtomically() {
        String maximumUnicodeDescription = "😀".repeat(4000);
        Complaint complaint = new Complaint(
                null, null, UUID.randomUUID(), ComplaintCategory.SERVICE,
                "الخدمة", maximumUnicodeDescription);
        assertThat(complaint.getDescription()).isEqualTo(maximumUnicodeDescription);

        assertThatThrownBy(() -> complaint.updateDetails(
                        ComplaintCategory.DELIVERY, "التوصيل", "😀".repeat(4001)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("description is invalid");
        assertThatThrownBy(() -> complaint.updateDetails(
                        ComplaintCategory.DELIVERY, "التوصيل", "وصف\nغير آمن"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("description is invalid");
        assertThatThrownBy(() -> complaint.updateDetails(
                        ComplaintCategory.DELIVERY, "التوصيل", "<iframe src=x></iframe>"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("description is invalid");

        assertThat(complaint.getCategory()).isEqualTo(ComplaintCategory.SERVICE);
        assertThat(complaint.getSubject()).isEqualTo("الخدمة");
        assertThat(complaint.getDescription()).isEqualTo(maximumUnicodeDescription);
    }

    @Test
    void matchesSkbJpaFieldContract() throws Exception {
        assertThat(Complaint.class.getSuperclass()).isEqualTo(BaseEntity.class);
        assertThat(Complaint.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(Complaint.class.getAnnotation(Table.class).name()).isEqualTo("complaints");
        assertColumn("customerId", "customer_id", true, false);
        assertColumn("orderId", "order_id", true, false);
        assertColumn("brandId", "brand_id", false, false);
        assertColumn("category", "category", false, true);
        assertColumn("subject", "subject", false, true);
        assertThat(field("subject").getAnnotation(Column.class).length()).isEqualTo(255);
        assertColumn("description", "description", false, true);
        assertThat(field("description").getAnnotation(Column.class).columnDefinition())
                .isEqualTo("TEXT");
        assertColumn("status", "status", false, true);
        assertColumn("assignedTo", "assigned_to", true, true);
        assertColumn("closedAt", "closed_at", true, true);
        assertThat(field("category").getAnnotation(Enumerated.class).value())
                .isEqualTo(EnumType.STRING);
        assertThat(field("status").getAnnotation(Enumerated.class).value())
                .isEqualTo(EnumType.STRING);
        assertThat(ComplaintStatus.values()).extracting(Enum::name).containsExactly(
                "OPEN", "IN_REVIEW", "WAITING_CUSTOMER", "RESOLVED", "REJECTED", "CLOSED");
    }

    private static Complaint complaint() {
        return new Complaint(
                null, null, UUID.randomUUID(), ComplaintCategory.OTHER,
                "Subject", "Description");
    }

    private static Field field(String name) throws NoSuchFieldException {
        return Complaint.class.getDeclaredField(name);
    }

    private static void assertColumn(
            String fieldName, String columnName, boolean nullable, boolean updatable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
        assertThat(column.updatable()).isEqualTo(updatable);
    }
}
