package com.ikal.ops.hr.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.UnpagedManagementList;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class HRWorkflowControllerContractTest {

    @Test
    void onboardingQueueKeepsItsDeclaredArrayWireContract() {
        var method = Arrays.stream(HRWorkflowController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals("listOnboardingCases"))
                .findFirst()
                .orElseThrow();

        assertThat(method.isAnnotationPresent(UnpagedManagementList.class)).isTrue();
    }
}
