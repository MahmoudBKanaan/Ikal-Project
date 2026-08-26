package com.ikal.ops.common.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import com.ikal.ops.security.CurrentUser;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.test.web.servlet.MockMvc;

@Tag("integration")
@SpringBootTest(
        classes = OpenApiGenerationIT.TestApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "springdoc.api-docs.path=/api-docs",
                "springdoc.swagger-ui.enabled=false"
        })
@AutoConfigureMockMvc(addFilters = false)
class OpenApiGenerationIT {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void generatesVersionedOpenApiDocumentFromRegisteredMvcOperations() throws Exception {
        mockMvc.perform(get("/api-docs/" + OpenApiConfig.API_GROUP)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.openapi").value(org.hamcrest.Matchers.startsWith("3.")))
                .andExpect(jsonPath("$.info.title").value("Ikal Operations Management API"))
                .andExpect(jsonPath("$.info.version").value("0.1.0"))
                .andExpect(jsonPath("$.paths['/api/v1/openapi-generation-test'].post.operationId")
                        .value("createFixture"))
                .andExpect(jsonPath("$.paths['/api/v1/openapi-generation-test'].post.requestBody.required")
                        .value(true))
                .andExpect(jsonPath("$.paths['/api/v1/openapi-generation-test/protected'].get"
                        + "['x-required-permissions'][0]").value("menu.read"))
                .andExpect(jsonPath("$.paths['/api/v1/openapi-generation-test/protected'].get"
                        + "['x-scope-policy']").value("EXACT"))
                .andExpect(jsonPath("$.paths['/api/v1/openapi-generation-test/protected'].get"
                        + ".responses.403.content['application/json'].schema['$ref']")
                        .value("#/components/schemas/ApiResponse"))
                .andExpect(jsonPath("$.components.schemas.ApiResponse.properties.success").exists())
                .andExpect(jsonPath("$.components.schemas.ApiResponse.properties.error['$ref']")
                        .value("#/components/schemas/ApiError"))
                .andExpect(jsonPath("$.components.schemas.OpenApiFixtureRequest.properties.name")
                        .exists())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.security[0].bearerAuth").isArray());
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration(exclude = {
            DataSourceAutoConfiguration.class,
            FlywayAutoConfiguration.class,
            HibernateJpaAutoConfiguration.class
    })
    @Import({OpenApiConfig.class, OpenApiFixtureController.class})
    static class TestApplication {
    }

    @RestController
    @RequestMapping("/api/v1/openapi-generation-test")
    static class OpenApiFixtureController {
        @PostMapping
        OpenApiFixtureResponse createFixture(@Valid @RequestBody OpenApiFixtureRequest request) {
            return new OpenApiFixtureResponse(request.name());
        }

        @GetMapping("/protected")
        @PreAuthorize("hasAuthority('menu.read')")
        ApiResponse<String> protectedFixture(CurrentUser user) {
            return ApiResponse.success("ok");
        }
    }

    record OpenApiFixtureRequest(@NotBlank String name) {
    }

    record OpenApiFixtureResponse(String name) {
    }
}
