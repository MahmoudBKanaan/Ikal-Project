package com.ikal.ops.crossmodule;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.integration.domain.OutboxEvent;
import com.ikal.ops.integration.repository.OutboxEventRepository;
import com.ikal.ops.notification.service.JobApplicationStatusNotificationListener;
import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import com.ikal.ops.recruitment.event.JobApplicationStatusChanged;
import com.ikal.ops.support.BaseIntegrationTest;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ContextConfiguration;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@EntityScan(basePackageClasses = OutboxEvent.class)
@EnableJpaRepositories(basePackageClasses = OutboxEventRepository.class)
@ContextConfiguration(classes = CrossModuleWorkflowIT.TestApplication.class)
class CrossModuleWorkflowIT extends BaseIntegrationTest {
    private final JdbcTemplate jdbc;
    private final OutboxEventRepository outbox;

    @Autowired
    CrossModuleWorkflowIT(JdbcTemplate jdbc, OutboxEventRepository outbox) {
        this.jdbc = jdbc;
        this.outbox = outbox;
    }

    @Test
    void recruitmentDomainEventCreatesDurableIntegrationOutboxRecordWithoutPii() {
        UUID applicationId = UUID.randomUUID();
        JobApplicationStatusChanged event = new JobApplicationStatusChanged(
                applicationId, "private.applicant@example.com", "ar",
                JobApplicationStatus.INTERVIEW, JobApplicationStatus.ACCEPTED,
                UUID.randomUUID(), Instant.parse("2026-07-14T12:00:00Z"));

        new JobApplicationStatusNotificationListener(outbox).onStatusChanged(event);
        outbox.flush();

        assertThat(outbox
                .findAllByAggregateTypeAndAggregateIdAndDeletedAtIsNullOrderByCreatedAtAsc(
                        "JobApplication", applicationId))
                .singleElement()
                .satisfies(stored -> {
                    assertThat(stored.getEventType())
                            .isEqualTo("JobApplication.StatusNotificationRequested");
                    assertThat(stored.getPayloadJson())
                            .contains(applicationId.toString(), "ACCEPTED", "ar")
                            .doesNotContain("private.applicant@example.com", "applicantEmail");
                });
    }

    @Test
    void hrAndRecruitmentMetadataReferenceFileModuleAssetsByForeignKey() {
        UUID companyId = jdbc.queryForObject(
                "SELECT id FROM ikal_companies ORDER BY created_at LIMIT 1", UUID.class);
        UUID employeeId = UUID.randomUUID();
        UUID employeeFileId = insertFile(companyId, "EMPLOYEE_DOCUMENT", "employee.pdf");
        UUID cvFileId = insertFile(companyId, "CV", "candidate.pdf");
        UUID jobPostId = UUID.randomUUID();
        UUID applicationId = UUID.randomUUID();

        jdbc.update("""
                INSERT INTO employees
                    (id, ikal_company_id, employee_number, full_name_en, full_name_ar,
                     phone, hire_date)
                VALUES (?, ?, 'EMP-XM-1', 'Cross Module Employee', 'موظف تكامل',
                        '+966500000001', DATE '2026-01-01')
                """, employeeId, companyId);
        jdbc.update("""
                INSERT INTO employee_documents (ikal_company_id, employee_id, type, file_id)
                VALUES (?, ?, 'EMPLOYMENT_CONTRACT', ?)
                """, companyId, employeeId, employeeFileId);
        jdbc.update("""
                INSERT INTO job_posts
                    (id, ikal_company_id, title_en, title_ar, description_en, description_ar,
                     requirements_en, requirements_ar, normalized_search_text, job_type,
                     status, published_at, applications_open_at, applications_close_at)
                VALUES (?, ?, 'Engineer', 'مهندس', 'Description', 'الوصف',
                        'Requirements', 'المتطلبات', 'engineer مهندس', 'FULL_TIME',
                        'PUBLISHED', now(), now() - INTERVAL '1 day', now() + INTERVAL '30 days')
                """, jobPostId, companyId);
        jdbc.update("""
                INSERT INTO job_applications
                    (id, ikal_company_id, job_post_id, applicant_name, applicant_email,
                     applicant_phone, cv_file_id, submitted_at)
                VALUES (?, ?, ?, 'Applicant', 'applicant@example.com', '+966500000002', ?, now())
                """, applicationId, companyId, jobPostId, cvFileId);

        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM employee_documents document
                JOIN file_assets file ON file.id = document.file_id
                WHERE document.employee_id = ? AND file.purpose = 'EMPLOYEE_DOCUMENT'
                """, Long.class, employeeId)).isEqualTo(1L);
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM job_applications application
                JOIN file_assets file ON file.id = application.cv_file_id
                WHERE application.id = ? AND file.purpose = 'CV'
                """, Long.class, applicationId)).isEqualTo(1L);
    }

    private UUID insertFile(UUID companyId, String purpose, String filename) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO file_assets
                    (id, ikal_company_id, original_filename, safe_display_filename,
                     storage_key, content_type, size_bytes, purpose, scan_status, status)
                VALUES (?, ?, ?, ?, ?, 'application/pdf', 1024, ?, 'CLEAN', 'ACTIVE')
                """, id, companyId, filename, filename, "files/" + UUID.randomUUID(), purpose);
        return id;
    }

    @SpringBootConfiguration
    static class TestApplication {
    }
}
