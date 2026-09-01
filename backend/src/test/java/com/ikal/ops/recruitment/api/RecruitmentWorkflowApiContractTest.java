package com.ikal.ops.recruitment.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.UnpagedManagementList;
import io.swagger.v3.oas.annotations.Operation;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag("architecture")
class RecruitmentWorkflowApiContractTest {
    @Test
    void exposesCanonicalQuestionInterviewAndCommunicationWorkflow() {
        route("listJobQuestions", GetMapping.class, "/jobs/{id}/questions", "recruitment.job.manage");
        route("createJobQuestion", PostMapping.class, "/jobs/{id}/questions", "recruitment.job.manage");
        route("updateJobQuestion", PatchMapping.class, "/questions/{id}", "recruitment.job.manage");
        route("reorderJobQuestions", PostMapping.class, "/jobs/{id}/questions/reorder", "recruitment.job.manage");
        route("listApplicationInterviews", GetMapping.class, "/applications/{id}/interviews", "recruitment.application.manage");
        route("createApplicationInterview", PostMapping.class, "/applications/{id}/interviews", "recruitment.application.manage");
        route("updateApplicationInterview", PatchMapping.class, "/interviews/{id}", "recruitment.application.manage");
        route("sendApplicantCommunication", PostMapping.class, "/applications/{id}/messages", "recruitment.application.manage");
        assertUnpagedList("listJobQuestions");
        assertUnpagedList("reorderJobQuestions");
    }

    private static void assertUnpagedList(String name) {
        Method method = Arrays.stream(RecruitmentWorkflowController.class.getDeclaredMethods())
                .filter(value -> value.getName().equals(name)).findFirst().orElseThrow();
        assertThat(method.getAnnotation(UnpagedManagementList.class)).isNotNull();
    }

    private static void route(String name,Class<? extends Annotation> mapping,String path,String permission){
        Method method=Arrays.stream(RecruitmentWorkflowController.class.getDeclaredMethods()).filter(value->value.getName().equals(name)).findFirst().orElseThrow();
        String[] paths=mapping==GetMapping.class?method.getAnnotation(GetMapping.class).value():mapping==PostMapping.class?method.getAnnotation(PostMapping.class).value():method.getAnnotation(PatchMapping.class).value();
        assertThat(paths).containsExactly(path);
        assertThat(method.getAnnotation(Operation.class).operationId()).isEqualTo(name);
        assertThat(method.getAnnotation(PreAuthorize.class).value()).contains(permission);
        if(mapping!=GetMapping.class)assertThat(Arrays.stream(method.getParameters()).anyMatch(parameter->parameter.getAnnotation(RequestHeader.class)!=null&&"Idempotency-Key".equals(parameter.getAnnotation(RequestHeader.class).value()))).isTrue();
    }
}
