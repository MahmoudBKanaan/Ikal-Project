package com.ikal.ops.security.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.security.service.ManagementIdentityProvisioner;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class KeycloakManagementIdentityProvisionerTest {

    private static final String SUBJECT = "d83ba48a-73f7-4c6e-8686-b91bb095dfb8";

    private final ObjectMapper mapper = new ObjectMapper();
    private final AtomicReference<String> createdBody = new AtomicReference<>();
    private HttpServer server;
    private URI baseUrl;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/realms/ikal-dev/protocol/openid-connect/token", exchange ->
                respond(exchange, 200, "{\"access_token\":\"service-token\"}"));
        server.createContext("/admin/realms/ikal-dev/users", this::users);
        server.start();
        baseUrl = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void createsTemporaryKeycloakCredentialAndReturnsStableSubject() throws Exception {
        ManagementIdentityProvisioner.ProvisionedIdentity result = provisioner().provision(
                " MANAGER@Example.com ", "Sara Manager", "temporary pass 123");

        assertThat(result.subject()).isEqualTo(SUBJECT);
        JsonNode body = mapper.readTree(createdBody.get());
        assertThat(body.path("username").textValue()).isEqualTo("manager@example.com");
        assertThat(body.path("email").textValue()).isEqualTo("manager@example.com");
        assertThat(body.path("firstName").textValue()).isEqualTo("Sara");
        assertThat(body.path("lastName").textValue()).isEqualTo("Manager");
        assertThat(body.path("credentials").get(0).path("temporary").booleanValue()).isTrue();
        assertThat(body.path("requiredActions").get(0).textValue()).isEqualTo("UPDATE_PASSWORD");
    }

    @Test
    void treatsExistingKeycloakUsernameAsDuplicateEmail() {
        server.removeContext("/admin/realms/ikal-dev/users");
        server.createContext("/admin/realms/ikal-dev/users", exchange -> respond(exchange, 409, "{}"));

        assertThatThrownBy(() -> provisioner().provision(
                        "manager@example.com", "Manager", "temporary pass 123"))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void deletesProvisionedIdentityDuringCompensation() {
        provisioner().deprovision(SUBJECT);
        assertThat(createdBody.get()).isEqualTo("DELETE:" + SUBJECT);
    }

    private KeycloakManagementIdentityProvisioner provisioner() {
        return new KeycloakManagementIdentityProvisioner(
                HttpClient.newHttpClient(), mapper, baseUrl, "ikal-dev",
                "ikal-backend-user-provisioner", "service-secret", true);
    }

    private void users(HttpExchange exchange) throws IOException {
        assertThat(exchange.getRequestHeaders().getFirst("Authorization")).isEqualTo("Bearer service-token");
        if ("POST".equals(exchange.getRequestMethod())) {
            createdBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            exchange.getResponseHeaders().add(
                    "Location", baseUrl + "/admin/realms/ikal-dev/users/" + SUBJECT);
            respond(exchange, 201, "");
            return;
        }
        if ("DELETE".equals(exchange.getRequestMethod())) {
            createdBody.set("DELETE:" + exchange.getRequestURI().getPath().substring(
                    exchange.getRequestURI().getPath().lastIndexOf('/') + 1));
            respond(exchange, 204, "");
            return;
        }
        respond(exchange, 405, "");
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, status == 204 ? -1 : bytes.length);
        if (bytes.length > 0) exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
