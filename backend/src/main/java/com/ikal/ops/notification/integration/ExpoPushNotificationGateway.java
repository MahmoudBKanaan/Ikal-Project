package com.ikal.ops.notification.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.common.context.OutboundRequestContext;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Expo Push Service adapter. Device tokens are supplied at delivery time and never logged. */
@Component
@ConditionalOnProperty(name = "ikal.notifications.push.provider", havingValue = "expo")
public class ExpoPushNotificationGateway implements PushNotificationGateway {
    private static final URI ENDPOINT = URI.create("https://exp.host/--/api/v2/push/send");
    private final HttpClient client;
    private final ObjectMapper mapper;
    private final String accessToken;

    @org.springframework.beans.factory.annotation.Autowired
    public ExpoPushNotificationGateway(ObjectMapper mapper,
            @Value("${ikal.notifications.push.expo-access-token:}") String accessToken) {
        this(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build(),
                mapper, accessToken);
    }

    ExpoPushNotificationGateway(HttpClient client, ObjectMapper mapper, String accessToken) {
        this.client = Objects.requireNonNull(client);
        this.mapper = Objects.requireNonNull(mapper);
        this.accessToken = accessToken == null ? "" : accessToken.trim();
    }

    @Override
    public void deliver(PushNotificationRequest request) {
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("to", request.destination());
            payload.put("title", request.title());
            payload.put("body", request.message());
            payload.put("sound", "default");
            payload.put("channelId", "orders");
            payload.put("data", request.data());
            HttpRequest.Builder builder = OutboundRequestContext.apply(HttpRequest.newBuilder(ENDPOINT))
                    .timeout(Duration.ofSeconds(10))
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(payload)));
            if (!accessToken.isBlank()) {
                builder.header("Authorization", "Bearer " + accessToken);
            }
            HttpResponse<String> response = client.send(
                    builder.build(), HttpResponse.BodyHandlers.ofString());
            boolean providerError = response.statusCode() >= 200 && response.statusCode() < 300
                    && "error".equals(mapper.readTree(response.body())
                            .path("data").path("status").asText());
            if (response.statusCode() < 200 || response.statusCode() >= 300 || providerError) {
                throw new IllegalStateException("push provider rejected notification");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("push provider request interrupted", exception);
        } catch (Exception exception) {
            throw new IllegalStateException("push provider delivery failed", exception);
        }
    }
}
