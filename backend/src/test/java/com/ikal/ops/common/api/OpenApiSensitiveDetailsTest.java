package com.ikal.ops.common.api;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class OpenApiSensitiveDetailsTest {

    @Test
    void sanitizerRemovesStorageSecretsAndCredentialExamples() {
        ObjectSchema schema = new ObjectSchema();
        schema.addProperty("displayName", new StringSchema().example("Ikal User"));
        schema.addProperty("passwordHash", new StringSchema().example("$2a$12$internal"));
        schema.addProperty("otp_hash", new StringSchema().example("sha256-internal"));
        schema.addProperty("refreshToken", new StringSchema()
                .example("rt_live_must_not_appear")
                ._default("internal-default")
                .description("Stored in security_refresh_tokens.token_hash"));
        OpenAPI api = new OpenAPI().components(new Components().addSchemas("SecurityDto", schema));

        new OpenApiConfig().sensitiveOpenApiSchemaSanitizer().customise(api);

        assertThat(schema.getProperties()).containsKey("displayName");
        assertThat(schema.getProperties()).doesNotContainKeys("passwordHash", "otp_hash");
        StringSchema token = (StringSchema) schema.getProperties().get("refreshToken");
        assertThat(token.getExample()).isNull();
        assertThat(token.getDefault()).isNull();
        assertThat(token.getFormat()).isEqualTo("password");
        assertThat(token.getDescription()).doesNotContain("security_refresh_tokens", "token_hash");
    }
}
