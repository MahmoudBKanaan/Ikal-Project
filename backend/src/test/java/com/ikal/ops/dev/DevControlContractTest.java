package com.ikal.ops.dev;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.time.AdjustableBusinessClock;
import com.ikal.ops.dev.api.DevControlController;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

class DevControlContractTest {
    @Test
    void controlPlaneIsDevOnlyAndRequiresDedicatedAuthority() {
        Profile profile = DevControlController.class.getAnnotation(Profile.class);
        PreAuthorize authorization = DevControlController.class.getAnnotation(PreAuthorize.class);
        assertThat(profile.value()).containsExactlyInAnyOrder("dev", "local");
        assertThat(authorization.value()).isEqualTo("hasAuthority('system.dev.simulate')");
    }

    @Test
    void serviceAlsoRequiresTheDevSuperAdminRole() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/com/ikal/ops/dev/service/DevControlService.java"));
        assertThat(source).contains("hasActiveDevSuperAdminRole", "DEV_SUPER_ADMIN role is required");
    }

    @Test
    void publishesEveryKnowledgeBaseOperationWithStableIds() {
        assertThat(Arrays.stream(DevControlController.class.getDeclaredMethods()).map(Method::getName))
                .contains("resetDevEnvironment", "getDevSeedManifest", "deliverDevMessage",
                        "failDevMessage", "runDevOutbox", "advanceDevTime",
                        "configureDevProviderFault", "clearDevProviderFaults",
                        "generateDevSecurityEvent");
    }

    @Test
    void businessClockAdvancesAndResetsDeterministically() {
        AdjustableBusinessClock clock = new AdjustableBusinessClock();
        var before = clock.instant();
        assertThat(clock.advance(Duration.ofHours(1))).isEqualTo(3600);
        assertThat(clock.instant()).isAfterOrEqualTo(before.plusSeconds(3600));
        clock.reset();
        assertThat(clock.offsetSeconds()).isZero();
    }
}
