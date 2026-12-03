package com.merchantplatform;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.merchantplatform.support.AbstractPostgresIT;
import com.merchantplatform.support.SchemaFingerprint;

/**
 * Startup acceptance: the application starts against PostgreSQL 18 with {@code ddl-auto=validate}, serves
 * health and API docs, protects everything else, and leaves every database object exactly as it found it.
 */
class ApplicationStartupIT extends AbstractPostgresIT {

    @Test
    void schemaIsLoadedAndUnchangedAfterStartup() {
        assertThat(SchemaFingerprint.tableCount(DB_URL, DB_USER, DB_PASSWORD)).isPositive();
        assertThat(SchemaFingerprint.of(DB_URL, DB_USER, DB_PASSWORD)).isEqualTo(BASELINE_FINGERPRINT);
    }

    @Test
    void healthEndpointIsPublicAndUp() {
        ResponseEntity<Map<String, Object>> response = get("/actuator/health", null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsEntry("status", "UP");
    }

    @Test
    void openApiDocumentIsPublic() {
        ResponseEntity<Map<String, Object>> response = get("/v3/api-docs", null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsKey("openapi");
    }

    @Test
    void protectedPathWithoutTokenReturns401Envelope() {
        ResponseEntity<Map<String, Object>> response = get("/api/v1/does-not-exist", null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).containsEntry("success", false);
        assertThat(message(response)).isEqualTo("Authentication is required");
        assertThat(response.getHeaders().getFirst("X-Request-Id")).isNotBlank();
    }
}
