package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.support.BaseIntegrationTest;
import com.ikal.ops.support.BaseUnitTest;
import com.ikal.ops.support.BaseWebMvcTest;
import com.ikal.ops.support.PostgresTestcontainersSupport;
import java.lang.reflect.Modifier;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.ActiveProfiles;

class BaseTestStructureTest {

    @Test
    void baseTestSupportClassesExistInSupportPackage() {
        assertThat(Path.of("src/test/java/com/ikal/ops/support/BaseUnitTest.java")).exists();
        assertThat(Path.of("src/test/java/com/ikal/ops/support/BaseWebMvcTest.java")).exists();
        assertThat(Path.of("src/test/java/com/ikal/ops/support/BaseIntegrationTest.java")).exists();
        assertThat(Path.of("src/test/resources/application-test.yml")).exists();
    }

    @Test
    void baseTestSupportClassesAreAbstractAndTaggedByTestType() {
        assertAbstractTagged(BaseUnitTest.class, "unit");
        assertAbstractTagged(BaseWebMvcTest.class, "web");
        assertAbstractTagged(BaseIntegrationTest.class, "integration");
    }

    @Test
    void webAndIntegrationBasesBuildOnLowerLevelTestSupport() {
        assertThat(BaseUnitTest.class).isAssignableFrom(BaseWebMvcTest.class);
        assertThat(PostgresTestcontainersSupport.class).isAssignableFrom(BaseIntegrationTest.class);
    }

    @Test
    void integrationBaseUsesSpringBootTestProfile() {
        ActiveProfiles activeProfiles = BaseIntegrationTest.class.getAnnotation(ActiveProfiles.class);

        assertThat(activeProfiles).isNotNull();
        assertThat(activeProfiles.value()).containsExactly("test");
    }

    private void assertAbstractTagged(Class<?> testSupportClass, String tag) {
        assertThat(Modifier.isAbstract(testSupportClass.getModifiers())).isTrue();
        assertThat(testSupportClass.getAnnotation(Tag.class)).isNotNull();
        assertThat(testSupportClass.getAnnotation(Tag.class).value()).isEqualTo(tag);
    }
}
