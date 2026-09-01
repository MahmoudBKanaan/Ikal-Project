package com.ikal.ops.recruitment;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.recruitment.domain.JobPost;
import com.ikal.ops.recruitment.dto.CreateJobPostRequest;
import com.ikal.ops.recruitment.dto.JobPostManagementResponse;
import com.ikal.ops.recruitment.dto.PublicJobResponse;
import com.ikal.ops.recruitment.dto.UpdateJobPostRequest;
import jakarta.persistence.Column;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class JobPostBilingualContentContractTest {
    private static final Map<String, String> COLUMNS = Map.of(
            "titleEn", "title_en",
            "titleAr", "title_ar",
            "descriptionEn", "description_en",
            "descriptionAr", "description_ar",
            "requirementsEn", "requirements_en",
            "requirementsAr", "requirements_ar");

    @Test
    void jobPostMapsAllSixFieldsToExplicitRequiredLanguageColumns() throws Exception {
        for (Map.Entry<String, String> mapping : COLUMNS.entrySet()) {
            Field field = JobPost.class.getDeclaredField(mapping.getKey());
            Column column = field.getAnnotation(Column.class);
            assertThat(column).as(mapping.getKey()).isNotNull();
            assertThat(column.name()).isEqualTo(mapping.getValue());
            assertThat(column.nullable()).isFalse();
            if (mapping.getKey().startsWith("title")) {
                assertThat(column.length()).isEqualTo(255);
            } else {
                assertThat(column.columnDefinition()).isEqualTo("TEXT");
            }
        }
    }

    @Test
    void schemaCreatesAndConstrainsAllSixLanguageColumns() throws Exception {
        String migration = Files.readString(Path.of("src", "main", "resources", "db",
                "migration", "V127__create_job_posts.sql"));

        assertThat(migration).contains(
                "title_en VARCHAR(255) NOT NULL", "title_ar VARCHAR(255) NOT NULL",
                "description_en TEXT NOT NULL", "description_ar TEXT NOT NULL",
                "requirements_en TEXT NOT NULL", "requirements_ar TEXT NOT NULL");
        COLUMNS.values().forEach(column -> assertThat(migration)
                .contains("ck_job_posts_" + column + "_not_blank",
                        "CHECK (btrim(" + column + ") <> '')"));
    }

    @Test
    void createUpdateAndManagementContractsExposeEveryBilingualPair() {
        assertAllPairs(CreateJobPostRequest.class);
        assertAllPairs(UpdateJobPostRequest.class);
        assertAllPairs(JobPostManagementResponse.class);
    }

    @Test
    void publicContractUsesLocalizedFieldsWithoutExposingManagementPairs() {
        assertThat(componentNames(PublicJobResponse.class))
                .contains("title", "description", "requirements")
                .doesNotContain(COLUMNS.keySet().toArray(String[]::new));
    }

    @Test
    void managementServicePropagatesAllSixFieldsForCreateAndUpdate() throws Exception {
        String service = source("recruitment/service/JobPostManagementService.java");

        COLUMNS.keySet().forEach(field -> assertThat(service).contains("request." + field + "()"));
        assertThat(service)
                .contains("job.updateContent(")
                .containsPattern("new\\s+JobPost\\s*\\(\\s*user\\.ikalCompanyId\\(\\)");
    }

    @Test
    void normalizedSearchIndexesArabicAndEnglishForEveryTextGroup() throws Exception {
        String domain = source("recruitment/domain/JobPost.java");

        assertThat(domain)
                .contains("ArabicSearchNormalizer.normalizeForSearch")
                .containsPattern("titleAr\\s*\\+\\s*\" \"\\s*\\+\\s*titleEn")
                .containsPattern("descriptionAr\\s*\\+\\s*\" \"\\s*\\+\\s*descriptionEn")
                .containsPattern("requirementsAr\\s*\\+\\s*\" \"\\s*\\+\\s*requirementsEn");
    }

    private static void assertAllPairs(Class<?> type) {
        assertThat(componentNames(type)).as(type.getSimpleName()).contains(
                "titleEn", "titleAr", "descriptionEn", "descriptionAr",
                "requirementsEn", "requirementsAr");
    }

    private static String[] componentNames(Class<?> type) {
        return Arrays.stream(type.getRecordComponents())
                .map(component -> component.getName()).toArray(String[]::new);
    }

    private static String source(String relativePath) throws Exception {
        return Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops")
                .resolve(relativePath));
    }
}
