package com.ikal.ops.content.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.content.domain.ContactMessage;
import com.ikal.ops.content.domain.ContactMessageStatus;
import com.ikal.ops.support.BaseIntegrationTest;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.context.ContextConfiguration;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@EntityScan(basePackages = {
        "com.ikal.ops.content.domain",
        "com.ikal.ops.organization.domain"
})
@EnableJpaRepositories(basePackageClasses = ContactMessageRepository.class)
@ContextConfiguration(classes = ContactMessageRepositoryTest.TestApplication.class)
class ContactMessageRepositoryTest extends BaseIntegrationTest {

    private final ContactMessageRepository repository;
    private final TestEntityManager entityManager;

    @Autowired
    ContactMessageRepositoryTest(
            ContactMessageRepository repository, TestEntityManager entityManager) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    @Test
    void managementSearchIsTenantScopedNewestFirstAndExcludesDeletedMessages() {
        UUID companyId = insertCompany("CONTACT-A");
        UUID otherCompanyId = insertCompany("CONTACT-B");
        ContactMessage older = save(companyId, "Ahmed", "ahmed@example.com",
                "+966501234561", "Older", Instant.parse("2026-07-15T08:00:00Z"));
        ContactMessage newer = save(companyId, "Sara", "sara@example.com",
                "+966501234562", "Newer", Instant.parse("2026-07-15T09:00:00Z"));
        ContactMessage deleted = save(companyId, "Deleted", "deleted@example.com",
                "+966501234563", "Deleted", Instant.parse("2026-07-15T10:00:00Z"));
        save(otherCompanyId, "Other tenant", "other@example.com",
                "+966501234564", "Other", Instant.parse("2026-07-15T11:00:00Z"));
        entityManager.flush();
        deleted.markDeleted(UUID.randomUUID());
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.searchManagement(companyId, null, null))
                .extracting(ContactMessage::getId)
                .containsExactly(newer.getId(), older.getId());
    }

    @Test
    void managementSearchFiltersByStatusAndCaseInsensitiveTriageText() {
        UUID companyId = insertCompany("CONTACT-C");
        ContactMessage review = save(companyId, "أحمد القحطاني", "ahmed@example.com",
                "+966501234565", "Order Help", Instant.parse("2026-07-15T08:00:00Z"));
        review.markInReview();
        save(companyId, "Sara", "sara@example.com",
                "+966501234566", "General", Instant.parse("2026-07-15T09:00:00Z"));
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.searchManagement(
                        companyId, ContactMessageStatus.IN_REVIEW, "AHMED"))
                .extracting(ContactMessage::getId)
                .containsExactly(review.getId());
        assertThat(repository.searchManagement(companyId, null, "+966501234565"))
                .extracting(ContactMessage::getId)
                .containsExactly(review.getId());
        assertThat(repository.searchManagement(companyId, null, "order help"))
                .extracting(ContactMessage::getId)
                .containsExactly(review.getId());
    }

    @Test
    void managementSearchSeparatesSpamFromLegitimateMessages() {
        UUID companyId = insertCompany("CONTACT-SPAM");
        ContactMessage spam = save(companyId, "Automated sender", "bot@example.com",
                "+966501234567", "Repeated promotion",
                Instant.parse("2026-07-15T08:00:00Z"));
        spam.markSpam();
        ContactMessage legitimate = save(companyId, "Customer", "customer@example.com",
                "+966501234568", "Support request",
                Instant.parse("2026-07-15T09:00:00Z"));
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.searchManagement(companyId, ContactMessageStatus.SPAM, null))
                .extracting(ContactMessage::getId)
                .containsExactly(spam.getId())
                .doesNotContain(legitimate.getId());
        assertThat(repository.searchManagement(companyId, ContactMessageStatus.NEW, null))
                .extracting(ContactMessage::getId)
                .containsExactly(legitimate.getId());
    }

    private ContactMessage save(UUID companyId, String name, String email, String phone,
            String subject, Instant submittedAt) {
        return repository.save(new ContactMessage(companyId, name, email, phone, subject,
                "Contact message body", "/contact", "IKAL_PUBLIC_APP", submittedAt));
    }

    private UUID insertCompany(String codePrefix) {
        return (UUID) entityManager.getEntityManager()
                .createNativeQuery("""
                        INSERT INTO ikal_companies (
                            name_en, name_ar, code, country_code, timezone,
                            default_currency, status
                        )
                        VALUES (
                            'Contact Test Company', 'شركة اختبار التواصل', :code,
                            'SA', 'Asia/Riyadh', 'SAR', 'ACTIVE'
                        )
                        RETURNING id
                        """)
                .setParameter("code", codePrefix + "-" + System.nanoTime())
                .getSingleResult();
    }

    @SpringBootConfiguration
    static class TestApplication {
    }
}
