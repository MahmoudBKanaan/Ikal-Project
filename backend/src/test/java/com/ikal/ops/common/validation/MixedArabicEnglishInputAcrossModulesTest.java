package com.ikal.ops.common.validation;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.complaint.domain.ComplaintCategory;
import com.ikal.ops.complaint.dto.CreateCustomerComplaintRequest;
import com.ikal.ops.content.dto.PublicContactMessageRequest;
import com.ikal.ops.hr.dto.CreateEmployeeRequest;
import com.ikal.ops.recruitment.dto.PublicJobApplicationRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Production DTO tests for SKB mixed Arabic/English input support and display-text preservation.
 */
@Tag("unit")
class MixedArabicEnglishInputAcrossModulesTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @Test
    void complaintAcceptsAndPreservesMixedScriptSubjectAndDescription() {
        String subject = "Order delayed - الطلب متأخر";
        String description = "Delivery took 90 minutes، ووصل الطلب بارداً.";
        CreateCustomerComplaintRequest request = new CreateCustomerComplaintRequest(
                UUID.randomUUID(), null, ComplaintCategory.DELIVERY, subject, description);

        assertThat(validator.validate(request)).isEmpty();
        assertThat(request.subject()).isEqualTo(subject);
        assertThat(request.description()).isEqualTo(description);
        assertThat(request.toCommand().subject()).isEqualTo(subject);
        assertThat(request.toCommand().description()).isEqualTo(description);
    }

    @Test
    void publicContactMessageAcceptsAndPreservesMixedScriptUserText() {
        String senderName = "Sara سارة";
        String subject = "Catering request / طلب ضيافة";
        String body = "Please contact me بعد الساعة ٥ مساءً.";
        PublicContactMessageRequest request = new PublicContactMessageRequest(
                senderName,
                "+966500000000",
                "sara@example.com",
                subject,
                body,
                "/contact",
                "IKAL_APP",
                null,
                null);

        assertThat(validator.validate(request)).isEmpty();
        assertThat(request.senderName()).isEqualTo(senderName);
        assertThat(request.subject()).isEqualTo(subject);
        assertThat(request.messageBody()).isEqualTo(body);
    }

    @Test
    void recruitmentApplicationAcceptsAndPreservesMixedScriptApplicantText() {
        String applicantName = "Mohammed محمد";
        String coverLetter = "Experienced barista ولدي خبرة ثلاث سنوات في إعداد القهوة.";
        PublicJobApplicationRequest request = new PublicJobApplicationRequest(
                UUID.randomUUID(),
                applicantName,
                "mohammed@example.com",
                "+966511111111",
                null,
                coverLetter,
                null);

        assertThat(validator.validate(request)).isEmpty();
        assertThat(request.applicantName()).isEqualTo(applicantName);
        assertThat(request.coverLetter()).isEqualTo(coverLetter);
    }

    @Test
    void hrEmployeeRequestAcceptsMixedScriptNamesWithoutRewritingDisplayValues() {
        String fullNameEn = "Abdullah Al-Qahtani عبدالله القحطاني";
        String fullNameAr = "عبدالله القحطاني (Abdullah Al-Qahtani)";
        CreateEmployeeRequest request = new CreateEmployeeRequest(
                null,
                null,
                "EMP-١٠٠7",
                fullNameEn,
                fullNameAr,
                "+966522222222",
                "abdullah@example.com",
                LocalDate.of(2026, 1, 15));

        assertThat(validator.validate(request)).isEmpty();
        assertThat(request.fullNameEn()).isEqualTo(fullNameEn);
        assertThat(request.fullNameAr()).isEqualTo(fullNameAr);
        assertThat(request.employeeNumber()).isEqualTo("EMP-١٠٠7");
    }
}
