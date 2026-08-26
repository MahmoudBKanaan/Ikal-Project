package com.ikal.ops.recruitment.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class RecruitmentJobWorkflowContractTest {
  @Test
  void exposesDedicatedListCreateEditPreviewLifecycleAndQuestionCrudContracts() throws Exception {
    String jobs = source("RecruitmentJobManagementController.java");
    String workflow = source("RecruitmentWorkflowController.java");
    assertThat(jobs)
        .contains(
            "operationId = \"listRecruitmentJobs\"",
            "operationId = \"createRecruitmentJob\"",
            "operationId = \"updateRecruitmentJob\"",
            "operationId = \"previewRecruitmentJob\"",
            "operationId = \"publishRecruitmentJob\"",
            "operationId = \"closeRecruitmentJob\"",
            "operationId = \"archiveRecruitmentJob\"");
    assertThat(workflow)
        .contains(
            "operationId = \"createJobQuestion\"",
            "operationId = \"updateJobQuestion\"",
            "operationId = \"deleteJobQuestion\"",
            "operationId = \"reorderJobQuestions\"");
  }

  private static String source(String name) throws Exception {
    return Files.readString(
        Path.of("src", "main", "java", "com", "ikal", "ops", "recruitment", "api", name));
  }
}
