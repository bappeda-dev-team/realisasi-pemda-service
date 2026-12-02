package cc.kertaskerja.integration.session;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * Konfigurasi session gateway untuk panggilan outbound antar-service.
 * Hanya digunakan pada profile "test"; prod berjalan tanpa mekanisme ini.
 */
@ConfigurationProperties("integration-session")
public record SessionProperties(
        @DefaultValue String loginUrl,
        @DefaultValue String username,
        @DefaultValue String password,
        @DefaultValue("X-Session-Id") String headerName,
        @DefaultValue("1h") Duration ttl
) {
}