package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.notification.service.ComplaintReplyNotificationListener;
import com.ikal.ops.notification.service.JobApplicationStatusNotificationListener;
import com.ikal.ops.notification.service.OrderStatusNotificationListener;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Tag("architecture")
class NotificationDomainEventArchitectureTest {
    private static final Path MAIN_SOURCE = Path.of("src", "main", "java", "com", "ikal", "ops");
    private static final List<String> CONTROLLER_FORBIDDEN_DEPENDENCIES = List.of(
            "ApplicationEventPublisher",
            "NotificationRepository",
            "InAppNotificationCreationService",
            "CreateInAppNotificationCommand",
            "EmailNotificationGateway",
            "SmsNotificationGateway",
            "WhatsAppNotificationGateway",
            "PushNotificationGateway");

    @Test
    void controllersCannotPublishEventsOrCreateNotificationsDirectly() throws Exception {
        List<String> violations = new ArrayList<>();
        try (var files = Files.walk(MAIN_SOURCE)) {
            for (Path controller : files
                    .filter(path -> path.getFileName().toString().endsWith("Controller.java"))
                    .toList()) {
                String source = Files.readString(controller, StandardCharsets.UTF_8);
                for (String forbidden : CONTROLLER_FORBIDDEN_DEPENDENCIES) {
                    if (source.contains(forbidden)) {
                        violations.add(MAIN_SOURCE.relativize(controller) + " uses " + forbidden);
                    }
                }
            }
        }

        assertThat(violations)
                .as("controllers must delegate business changes; notification listeners consume events")
                .isEmpty();
    }

    @Test
    void businessNotificationListenersConsumeDomainEventsOnlyAfterCommit() {
        assertAfterCommitDomainEventListener(ComplaintReplyNotificationListener.class,
                "com.ikal.ops.complaint.event");
        assertAfterCommitDomainEventListener(OrderStatusNotificationListener.class,
                "com.ikal.ops.order.service");
        assertDomainEventListener(JobApplicationStatusNotificationListener.class,
                "com.ikal.ops.recruitment.event", TransactionPhase.BEFORE_COMMIT);
    }

    private static void assertAfterCommitDomainEventListener(
            Class<?> listenerType, String eventPackage) {
        assertDomainEventListener(listenerType, eventPackage, TransactionPhase.AFTER_COMMIT);
    }

    private static void assertDomainEventListener(
            Class<?> listenerType, String eventPackage, TransactionPhase phase) {
        List<Method> listenerMethods = List.of(listenerType.getDeclaredMethods()).stream()
                .filter(method -> method.isAnnotationPresent(TransactionalEventListener.class))
                .toList();

        assertThat(listenerMethods).as(listenerType.getSimpleName()).hasSize(1);
        Method method = listenerMethods.getFirst();
        assertThat(method.getAnnotation(TransactionalEventListener.class).phase())
                .isEqualTo(phase);
        assertThat(method.getParameterTypes()).hasSize(1);
        assertThat(method.getParameterTypes()[0].getPackageName()).isEqualTo(eventPackage);
    }
}
