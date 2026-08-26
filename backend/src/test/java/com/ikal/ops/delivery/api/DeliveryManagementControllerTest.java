package com.ikal.ops.delivery.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.ikal.ops.delivery.service.DeliveryManagementService;
import io.swagger.v3.oas.annotations.Operation;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

class DeliveryManagementControllerTest {
    @SuppressWarnings("unused")
    private final DeliveryManagementController controller =
            new DeliveryManagementController(mock(DeliveryManagementService.class));

    @Test
    void exposesDedicatedKbDeliveryContractsAndGeneratedOperationIds() {
        assertThat(DeliveryManagementController.class.getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/v1");
        readEndpoint("searchDeliveryZones", GetMapping.class);
        endpoint("createDeliveryZone", PostMapping.class, "delivery.manage");
        endpoint("updateDeliveryZone", PatchMapping.class, "delivery.manage");
        readEndpoint("searchDeliveryCouriers", GetMapping.class);
        endpoint("createDeliveryCourier", PostMapping.class, "delivery.manage");
        endpoint("updateDeliveryCourier", PatchMapping.class, "delivery.manage");
        readEndpoint("searchDeliveries", GetMapping.class);
        readEndpoint("getDelivery", GetMapping.class);
        endpoint("assignDeliveryCourier", PostMapping.class, "delivery.manage");
        endpoint("markDeliveryPickedUp", PostMapping.class, "delivery.manage");
        endpoint("markDeliveryOutForDelivery", PostMapping.class, "delivery.manage");
        endpoint("markDeliveryDelivered", PostMapping.class, "delivery.manage");
        endpoint("markDeliveryFailed", PostMapping.class, "delivery.manage");
        endpoint("updateDeliveryLocation", PostMapping.class, "delivery.manage");
    }

    private static void endpoint(String operationId, Class<? extends Annotation> mapping, String permission) {
        Method method = Arrays.stream(DeliveryManagementController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals(operationId)).findFirst().orElseThrow();
        assertThat(method.getAnnotation(mapping)).isNotNull();
        assertThat(method.getAnnotation(Operation.class).operationId()).isEqualTo(operationId);
        assertThat(method.getAnnotation(PreAuthorize.class).value()).contains(permission);
    }

    private static void readEndpoint(String operationId, Class<? extends Annotation> mapping) {
        Method method = Arrays.stream(DeliveryManagementController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals(operationId)).findFirst().orElseThrow();
        assertThat(method.getAnnotation(mapping)).isNotNull();
        assertThat(method.getAnnotation(Operation.class).operationId()).isEqualTo(operationId);
        assertThat(method.getAnnotation(PreAuthorize.class).value())
                .contains("delivery.read", "delivery.manage");
    }
}
