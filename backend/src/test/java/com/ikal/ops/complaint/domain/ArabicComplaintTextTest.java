package com.ikal.ops.complaint.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.complaint.dto.ComplaintReplyResponse;
import com.ikal.ops.complaint.dto.CustomerComplaintSummary;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ArabicComplaintTextTest {
    private static final String SUBJECT = "تأخر وصول الطلب";
    private static final String DESCRIPTION =
            "وصل الطلب متأخرًا وكانت الوجبة باردة، أرجو مراجعة المشكلة.";

    @Test
    void preservesArabicComplaintTextExactlyWithoutTransliteration() {
        Complaint complaint = new Complaint(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                ComplaintCategory.DELIVERY, "  " + SUBJECT + "  ",
                "  " + DESCRIPTION + "  ");

        assertThat(complaint.getSubject()).isEqualTo("  " + SUBJECT + "  ");
        assertThat(complaint.getDescription()).isEqualTo("  " + DESCRIPTION + "  ");
        assertThat(complaint.getSubject()).contains("تأخر");
        assertThat(complaint.getDescription()).contains("الوجبة باردة");
    }

    @Test
    void updatesArabicSubjectDescriptionAndCategoryAtomically() {
        Complaint complaint = complaint();

        complaint.updateDetails(
                ComplaintCategory.SERVICE,
                "الخدمة داخل الفرع",
                "انتظرت وقتًا طويلًا وأحتاج إلى متابعة الشكوى.");

        assertThat(complaint.getCategory()).isEqualTo(ComplaintCategory.SERVICE);
        assertThat(complaint.getSubject()).isEqualTo("الخدمة داخل الفرع");
        assertThat(complaint.getDescription()).isEqualTo(
                "انتظرت وقتًا طويلًا وأحتاج إلى متابعة الشكوى.");
    }

    @Test
    void preservesArabicReplyBodyAndCustomerVisibility() {
        UUID complaintId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        Instant createdAt = Instant.parse("2026-07-14T12:00:00Z");
        ComplaintReply reply = new ComplaintReply(
                complaintId, actorId,
                "  تم استلام الشكوى وجارٍ التواصل مع الفرع.  ", true, createdAt);

        assertThat(reply.getBody()).isEqualTo(
                "  تم استلام الشكوى وجارٍ التواصل مع الفرع.  ");
        assertThat(reply.isCustomerVisible()).isTrue();
        assertThat(reply.getCreatedAt()).isEqualTo(createdAt);
    }

    @Test
    void serializesArabicCustomerAndReplyDtosAsUtf8Text() throws Exception {
        ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
        UUID complaintId = UUID.randomUUID();
        Instant createdAt = Instant.parse("2026-07-14T12:00:00Z");
        CustomerComplaintSummary complaint = new CustomerComplaintSummary(
                complaintId, null, UUID.randomUUID(), "DELIVERY", SUBJECT, "OPEN",
                createdAt, null);
        ComplaintReplyResponse reply = new ComplaintReplyResponse(
                UUID.randomUUID(), complaintId, UUID.randomUUID(),
                "تم حل المشكلة مع العميل.", true, createdAt);

        String complaintJson = mapper.writeValueAsString(complaint);
        String replyJson = mapper.writeValueAsString(reply);

        assertThat(complaintJson).contains(SUBJECT).doesNotContain("\\u062a");
        assertThat(replyJson).contains("تم حل المشكلة مع العميل.")
                .doesNotContain("\\u062a");
    }

    @Test
    void appliesUnicodeCodePointLimitsToArabicText() {
        String maximumSubject = "ش".repeat(255);
        String maximumDescription = "و".repeat(4000);
        Complaint complaint = new Complaint(
                null, null, UUID.randomUUID(), ComplaintCategory.OTHER,
                maximumSubject, maximumDescription);
        assertThat(complaint.getSubject().codePointCount(0, complaint.getSubject().length()))
                .isEqualTo(255);
        assertThat(complaint.getDescription().codePointCount(0, complaint.getDescription().length()))
                .isEqualTo(4000);

        assertThatThrownBy(() -> complaint.updateDetails(
                        ComplaintCategory.OTHER, "ش".repeat(256), DESCRIPTION))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("subject is invalid");
        assertThatThrownBy(() -> complaint.updateDetails(
                        ComplaintCategory.OTHER, SUBJECT, "و".repeat(4001)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("description is invalid");
    }

    @Test
    void rejectsControlCharactersAndDangerousMarkupInsideArabicTextAtomically() {
        Complaint complaint = complaint();

        assertThatThrownBy(() -> complaint.updateDetails(
                        ComplaintCategory.SERVICE,
                        "شكوى<script>alert(1)</script>",
                        "وصف عربي سليم"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("subject is invalid");
        assertThatThrownBy(() -> complaint.updateDetails(
                        ComplaintCategory.SERVICE,
                        "شكوى الخدمة",
                        "وصف عربي\nغير مسموح"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("description is invalid");

        assertThat(complaint.getCategory()).isEqualTo(ComplaintCategory.OTHER);
        assertThat(complaint.getSubject()).isEqualTo(SUBJECT);
        assertThat(complaint.getDescription()).isEqualTo(DESCRIPTION);
    }

    private static Complaint complaint() {
        return new Complaint(
                UUID.randomUUID(), null, UUID.randomUUID(), ComplaintCategory.OTHER,
                SUBJECT, DESCRIPTION);
    }
}
