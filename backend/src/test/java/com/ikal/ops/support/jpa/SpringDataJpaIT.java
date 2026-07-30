package com.ikal.ops.support.jpa;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.support.BaseIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.boot.autoconfigure.domain.EntityScan;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@EntityScan(basePackageClasses = JpaCompanySmokeEntity.class)
@EnableJpaRepositories(basePackageClasses = JpaCompanySmokeRepository.class)
class SpringDataJpaIT extends BaseIntegrationTest {

    private final JpaCompanySmokeRepository repository;
    private final TestEntityManager entityManager;

    @Autowired
    SpringDataJpaIT(JpaCompanySmokeRepository repository, TestEntityManager entityManager) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    @Test
    void springDataJpaPersistsAndReadsUsingPostgresSchema() {
        JpaCompanySmokeEntity saved = repository.save(new JpaCompanySmokeEntity("IKAL-JPA-TEST"));
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findById(saved.getId())).isPresent();
    }

    @Test
    void springDataJpaIncrementsOptimisticLockVersionOnUpdate() {
        JpaCompanySmokeEntity saved = repository.save(new JpaCompanySmokeEntity("IKAL-JPA-VERSION-TEST"));
        entityManager.flush();

        assertThat(saved.getVersion()).isZero();

        saved.rename("Ikal Test Company Updated");
        entityManager.flush();
        entityManager.clear();

        JpaCompanySmokeEntity updated = repository.findById(saved.getId()).orElseThrow();

        assertThat(updated.getVersion()).isEqualTo(1L);
    }
}
