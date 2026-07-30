package com.ikal.ops.organization.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.organization.domain.CompanyStatus;
import com.ikal.ops.organization.domain.IkalCompany;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.domain.LegalEntityCertificate;
import com.ikal.ops.support.BaseIntegrationTest;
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
@EntityScan(basePackageClasses = {IkalCompany.class, Brand.class, LegalEntity.class, LegalEntityCertificate.class})
@EnableJpaRepositories(basePackageClasses = IkalCompanyRepository.class)
@ContextConfiguration(classes = IkalCompanyRepositoryTest.TestApplication.class)
class IkalCompanyRepositoryTest extends BaseIntegrationTest {

    private final IkalCompanyRepository repository;
    private final TestEntityManager entityManager;

    @Autowired
    IkalCompanyRepositoryTest(IkalCompanyRepository repository, TestEntityManager entityManager) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    @Test
    void persistsFindsAndExcludesSoftDeletedCompanies() {
        String companyCode = uniqueCode("ORG-A");
        IkalCompany company = new IkalCompany("Ikal Group", "Ikal Group AR", companyCode);
        company.changeDefaultCurrency("USD");
        company.changeTimezone("Asia/Dubai");
        IkalCompany deletedCompany = new IkalCompany("Deleted Group", "Deleted Group AR", uniqueCode("ORG-B"));
        repository.save(company);
        repository.save(deletedCompany);
        entityManager.flush();

        deletedCompany.markDeleted(company.getId());
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findByCode(company.getCode()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getNameEn()).isEqualTo("Ikal Group");
                    assertThat(found.getNameAr()).isEqualTo("Ikal Group AR");
                    assertThat(found.getCode()).isEqualTo(companyCode);
                    assertThat(found.getCountryCode()).isEqualTo("SA");
                    assertThat(found.getTimezone()).isEqualTo("Asia/Dubai");
                    assertThat(found.getDefaultCurrency()).isEqualTo("USD");
                    assertThat(found.getStatus()).isEqualTo(CompanyStatus.ACTIVE);
                    assertThat(found.getCreatedAt()).isNotNull();
                    assertThat(found.getUpdatedAt()).isNotNull();
                    assertThat(found.getVersion()).isNotNull();
                });
        assertThat(repository.findAccessibleById(company.getId())).isPresent();
        assertThat(repository.findAccessibleById(deletedCompany.getId())).isEmpty();
        assertThat(repository.searchAccessible(companyCode))
                .extracting(IkalCompany::getId)
                .containsExactly(company.getId());
    }

    @Test
    void persistsLifecycleChanges() {
        IkalCompany company = repository.save(new IkalCompany(
                "Ikal Group",
                "Ikal Group AR",
                uniqueCode("ORG-C")));
        entityManager.flush();

        company.suspend("temporary hold");
        company.rename("Ikal Holding", "Ikal Holding AR");
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findById(company.getId()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getStatus()).isEqualTo(CompanyStatus.SUSPENDED);
                    assertThat(found.getNameEn()).isEqualTo("Ikal Holding");
                    assertThat(found.getNameAr()).isEqualTo("Ikal Holding AR");
                });
    }

    private static String uniqueCode(String prefix) {
        return prefix + "-" + System.nanoTime();
    }

    @SpringBootConfiguration
    static class TestApplication {
    }
}
