package cc.kertaskerja.integration.session;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/**
 * Menyediakan session id untuk panggilan outbound ke service lain melalui gateway.
 * Gateway memverifikasi session lewat header (default {@code X-Session-Id}), bukan bearer token.
 *
 * <p>Hanya diaktifkan pada profile "test"; prod tidak memakai mekanisme ini.</p>
 */
public class IntegrationSessionProvider {

    private static final Logger log = LoggerFactory.getLogger(IntegrationSessionProvider.class);

    private final SessionProperties properties;
    private final ObjectMapper objectMapper;
    private final WebClient loginClient;

    private volatile String cachedSessionId;
    private volatile Instant refreshAt = Instant.MIN;

    public IntegrationSessionProvider(SessionProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.loginClient = WebClient.create();
    }

    public ExchangeFilterFunction sessionHeaderFilter() {
        return (request, next) -> sessionId()
                .map(sessionId -> ClientRequest.from(request)
                        .header(headerName(), sessionId)
                        .build())
                .flatMap(next::exchange);
    }

    public Mono<String> sessionId() {
        if (!isConfigured()) {
            return Mono.empty();
        }
        return Mono.defer(this::resolveSession);
    }

    private boolean isConfigured() {
        return !isBlank(properties.loginUrl())
                && !isBlank(properties.username())
                && !isBlank(properties.password());
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private String headerName() {
        return isBlank(properties.headerName()) ? "X-Session-Id" : properties.headerName();
    }

    private Duration ttl() {
        return properties.ttl() != null ? properties.ttl() : Duration.ofHours(1);
    }

    private Mono<String> resolveSession() {
        String cached = cachedSessionId;
        if (cached != null && Instant.now().isBefore(refreshAt)) {
            return Mono.just(cached);
        }
        return login()
                .doOnSuccess(sessionId -> {
                    cachedSessionId = sessionId;
                    refreshAt = Instant.now().plus(ttl());
                })
                .doOnError(error -> {
                    cachedSessionId = null;
                    refreshAt = Instant.MIN;
                })
                .cache();
    }

    private Mono<String> login() {
        return loginClient.post()
                .uri(properties.loginUrl())
                .bodyValue(Map.of("username", properties.username(), "password", properties.password()))
                .retrieve()
                .bodyToMono(String.class)
                .map(this::extractSessionId);
    }

    private String extractSessionId(String payload) {
        try {
            JsonNode root = objectMapper.readTree(payload);
            JsonNode sessionId = root.path("sessionId");
            if (!sessionId.isTextual() || sessionId.asText().isBlank()) {
                throw new IllegalStateException("login response does not contain sessionId");
            }
            return sessionId.asText();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to parse login response", e);
        }
    }
}