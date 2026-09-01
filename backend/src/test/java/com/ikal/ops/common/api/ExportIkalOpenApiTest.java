package com.ikal.ops.common.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.IkalOpsApplication;
import io.swagger.v3.core.util.Yaml;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Writes the Springdoc {@code ikal-api-v1} document for the current backend tree.
 * Uses the workstation dev stack (Postgres 5433, Redis 6380, MinIO 10000).
 * Invoke with {@code -Dikal.openapi.export=true}.
 */
@Tag("integration")
@EnabledIfSystemProperty(named = "ikal.openapi.export", matches = "true")
@ActiveProfiles("dev")
@SpringBootTest(
        classes = IkalOpsApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "server.port=-1",
                "spring.datasource.url=jdbc:postgresql://127.0.0.1:5433/ikal_ops_dev",
                "spring.datasource.username=ikal",
                "spring.datasource.password=ikal_dev_password",
                "spring.data.redis.host=127.0.0.1",
                "spring.data.redis.port=6380",
                "spring.flyway.enabled=${ikal.openapi.flyway-enabled:true}",
                "spring.jpa.hibernate.ddl-auto=${ikal.openapi.ddl-auto:validate}",
                "springdoc.api-docs.path=/api-docs",
                "springdoc.swagger-ui.enabled=false",
                "management.health.redis.enabled=false",
                "management.health.mail.enabled=false",
                "ikal.security.cookie-sessions-enabled=false",
                "ikal.object-storage.enabled=true",
                "ikal.object-storage.endpoint=http://127.0.0.1:10000",
                "ikal.object-storage.internal-endpoint=http://127.0.0.1:10000",
                "ikal.object-storage.access-key=ikal_dev_minio",
                "ikal.object-storage.secret-key=ikal_dev_minio_password",
                "ikal.object-storage.bucket=ikal-dev",
                "ikal.object-storage.region=local"
        })
@AutoConfigureMockMvc(addFilters = false)
class ExportIkalOpenApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void writesExactSpringdocYamlForIkalApiV1() throws Exception {
        MvcResult yamlAttempt = mockMvc.perform(get("/api-docs.yaml/" + OpenApiConfig.API_GROUP)
                        .accept("application/vnd.oai.openapi", "application/yaml", MediaType.ALL_VALUE))
                .andReturn();
        String body;
        if (yamlAttempt.getResponse().getStatus() == 200
                && yamlAttempt.getResponse().getContentAsString().startsWith("openapi:")) {
            body = yamlAttempt.getResponse().getContentAsString(StandardCharsets.UTF_8);
        } else {
            MvcResult jsonResult = mockMvc.perform(get("/api-docs/" + OpenApiConfig.API_GROUP)
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andReturn();
            String json = jsonResult.getResponse().getContentAsString(StandardCharsets.UTF_8);
            body = Yaml.mapper().writeValueAsString(Yaml.mapper().readTree(json));
        }
        assertThat(body).startsWith("openapi:");
        assertThat(body).contains("/api/v1/");

        Path output = Path.of(System.getProperty(
                        "ikal.openapi.output", "../contracts/openapi/ikal-api.yaml"))
                .toAbsolutePath()
                .normalize();
        Files.createDirectories(output.getParent());
        Files.writeString(output, body.endsWith("\n") ? body : body + "\n", StandardCharsets.UTF_8);
        assertThat(output).exists();
    }
}
