package cc.kertaskerja.integration.session;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.web.reactive.function.client.WebClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Memasang session header gateway pada semua {@code WebClient.Builder} Spring.
 * Berada di bawah profile "test" agar prod (tanpa profile ini) tidak terpengaruh.
 */
@Configuration
@Profile("test")
public class IntegrationSessionConfig {

    @Bean
    IntegrationSessionProvider integrationSessionProvider(
            SessionProperties sessionProperties,
            ObjectMapper objectMapper
    ) {
        return new IntegrationSessionProvider(sessionProperties, objectMapper);
    }

    @Bean
    WebClientCustomizer sessionWebClientCustomizer(IntegrationSessionProvider provider) {
        return builder -> builder.filter(provider.sessionHeaderFilter());
    }
}