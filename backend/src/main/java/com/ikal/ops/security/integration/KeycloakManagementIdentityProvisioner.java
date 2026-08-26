package com.ikal.ops.security.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.common.exception.IntegrationException;
import com.ikal.ops.common.context.OutboundRequestContext;
import com.ikal.ops.security.service.ManagementIdentityProvisioner;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Provisions Management SPA identities through Keycloak's Admin REST API. */
@Component
public class KeycloakManagementIdentityProvisioner implements ManagementIdentityProvisioner {

    private final HttpClient client;
    private final ObjectMapper mapper;
    private final URI baseUrl;
    private final String realm;
    private final String clientId;
    private final String clientSecret;
    private final boolean enabled;

    @org.springframework.beans.factory.annotation.Autowired
    public KeycloakManagementIdentityProvisioner(
            ObjectMapper mapper,
            @Value("${ikal.auth.management-provisioning.base-url:http://localhost:18080}") URI baseUrl,
            @Value("${ikal.auth.management-provisioning.realm:ikal-dev}") String realm,
            @Value("${ikal.auth.management-provisioning.client-id:}") String clientId,
            @Value("${ikal.auth.management-provisioning.client-secret:}") String clientSecret,
            @Value("${ikal.auth.management-provisioning.enabled:false}") boolean enabled) {
        this(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build(), mapper,
                baseUrl, realm, clientId, clientSecret, enabled);
    }

    KeycloakManagementIdentityProvisioner(
            HttpClient client,
            ObjectMapper mapper,
            URI baseUrl,
            String realm,
            String clientId,
            String clientSecret,
            boolean enabled) {
        this.client = Objects.requireNonNull(client, "client is required");
        this.mapper = Objects.requireNonNull(mapper, "mapper is required");
        this.baseUrl = normalizeBaseUrl(baseUrl);
        this.realm = requireSegment(realm, "realm");
        this.clientId = clientId == null ? "" : clientId.trim();
        this.clientSecret = clientSecret == null ? "" : clientSecret;
        this.enabled = enabled;
    }

    @Override
    public ProvisionedIdentity provision(String email, String displayName, String temporaryPassword) {
        requireConfigured();
        String normalizedEmail = Objects.requireNonNull(email, "email is required")
                .trim().toLowerCase(Locale.ROOT);
        Name name = Name.from(displayName);
        String accessToken = accessToken();
        Map<String, Object> representation = Map.of(
                "username", normalizedEmail,
                "email", normalizedEmail,
                "emailVerified", true,
                "enabled", true,
                "firstName", name.first(),
                "lastName", name.last(),
                "requiredActions", List.of("UPDATE_PASSWORD"),
                "credentials", List.of(Map.of(
                        "type", "password",
                        "value", Objects.requireNonNull(temporaryPassword, "temporaryPassword is required"),
                        "temporary", true)));
        HttpResponse<String> response = send(OutboundRequestContext.apply(HttpRequest.newBuilder(usersUri()))
                .timeout(Duration.ofSeconds(10))
                .header("Authorization", "Bearer " + accessToken)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(writeJson(representation)))
                .build());
        if (response.statusCode() == 409) {
            throw BusinessRuleException.duplicateEmail();
        }
        if (response.statusCode() != 201) {
            throw IntegrationException.providerUnavailable();
        }
        URI location = response.headers().firstValue("Location")
                .map(URI::create)
                .orElseThrow(IntegrationException::providerUnavailable);
        String path = location.getPath();
        String subject = path.substring(path.lastIndexOf('/') + 1);
        if (subject.isBlank()) throw IntegrationException.providerUnavailable();
        return new ProvisionedIdentity(subject);
    }

    @Override
    public void deprovision(String subject) {
        requireConfigured();
        String normalizedSubject = requireSegment(subject, "subject");
        HttpResponse<String> response = send(OutboundRequestContext.apply(HttpRequest.newBuilder(
                        URI.create(usersUri() + "/" + normalizedSubject)))
                .timeout(Duration.ofSeconds(10))
                .header("Authorization", "Bearer " + accessToken())
                .DELETE()
                .build());
        if (response.statusCode() != 204 && response.statusCode() != 404) {
            throw IntegrationException.providerUnavailable();
        }
    }

    private String accessToken() {
        String form = "grant_type=client_credentials&client_id=" + encode(clientId)
                + "&client_secret=" + encode(clientSecret);
        HttpResponse<String> response = send(OutboundRequestContext.apply(HttpRequest.newBuilder(tokenUri()))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build());
        if (response.statusCode() != 200) throw IntegrationException.providerUnavailable();
        try {
            JsonNode token = mapper.readTree(response.body()).path("access_token");
            if (!token.isTextual() || token.textValue().isBlank()) {
                throw IntegrationException.providerUnavailable();
            }
            return token.textValue();
        } catch (IOException exception) {
            throw IntegrationException.providerUnavailable();
        }
    }

    private HttpResponse<String> send(HttpRequest request) {
        try {
            return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw IntegrationException.providerTimeout();
        } catch (IOException exception) {
            throw IntegrationException.providerUnavailable();
        }
    }

    private String writeJson(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (IOException exception) {
            throw IntegrationException.generic();
        }
    }

    private URI tokenUri() {
        return URI.create(baseUrl + "/realms/" + realm + "/protocol/openid-connect/token");
    }

    private URI usersUri() {
        return URI.create(baseUrl + "/admin/realms/" + realm + "/users");
    }

    private void requireConfigured() {
        if (!enabled || clientId.isBlank() || clientSecret.isBlank()) {
            throw IntegrationException.providerUnavailable();
        }
    }

    private static URI normalizeBaseUrl(URI value) {
        Objects.requireNonNull(value, "baseUrl is required");
        String normalized = value.toString().replaceFirst("/+$", "");
        URI result = URI.create(normalized);
        if (!List.of("http", "https").contains(result.getScheme()) || result.getHost() == null) {
            throw new IllegalArgumentException("baseUrl must be an HTTP origin");
        }
        return result;
    }

    private static String requireSegment(String value, String name) {
        if (value == null || !value.matches("[A-Za-z0-9._@-]+")) {
            throw new IllegalArgumentException(name + " is invalid");
        }
        return value;
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private record Name(String first, String last) {
        static Name from(String displayName) {
            String normalized = Objects.requireNonNull(displayName, "displayName is required").trim();
            int separator = normalized.indexOf(' ');
            return separator < 0
                    ? new Name(normalized, "Account")
                    : new Name(normalized.substring(0, separator), normalized.substring(separator + 1).trim());
        }
    }
}
