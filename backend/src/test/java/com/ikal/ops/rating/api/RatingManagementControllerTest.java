package com.ikal.ops.rating.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.ikal.ops.rating.service.RatingModerationService;
import io.swagger.v3.oas.annotations.Operation;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

class RatingManagementControllerTest {
    @SuppressWarnings("unused")
    private final RatingManagementController controller =
            new RatingManagementController(mock(RatingModerationService.class));

    @Test
    void exposesCanonicalDedicatedRatingModerationContracts() {
        assertThat(RatingManagementController.class.getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/v1/ratings");
        endpoint("searchRatings", GetMapping.class);
        endpoint("getRating", GetMapping.class);
        endpoint("publishRating", PostMapping.class);
        endpoint("hideRating", PostMapping.class);
        endpoint("rejectRating", PostMapping.class);
    }

    private static void endpoint(String operationId, Class<? extends Annotation> mapping) {
        Method method = Arrays.stream(RatingManagementController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals(operationId)).findFirst().orElseThrow();
        assertThat(method.getAnnotation(mapping)).isNotNull();
        assertThat(method.getAnnotation(Operation.class).operationId()).isEqualTo(operationId);
        assertThat(method.getAnnotation(PreAuthorize.class).value()).contains("rating.moderate");
    }
}
