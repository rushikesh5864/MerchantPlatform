package com.merchantplatform.support;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;

/**
 * Base class for the PostgreSQL integration tests. The database is, in order of preference:
 * <ol>
 *   <li>an existing PostgreSQL named by {@code TEST_DB_URL} (environment variable or {@code -D} property),
 *       already loaded with the schema dump and the seed scripts — no Docker needed
 *       (see scripts/setup-test-db.ps1);</li>
 *   <li>otherwise a throw-away PostgreSQL 18 container (needs Docker), loaded the same way.</li>
 * </ol>
 * With neither available the tests are skipped with a clear reason, never failed.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "DB_USERNAME=unused",
                "DB_PASSWORD=unused",
                "JWT_SECRET=aW50ZWdyYXRpb24tdGVzdC1qd3Qtc2VjcmV0LWtleS0wMTIzNDU2Nzg5",
                "OTP_PEPPER=aW50ZWdyYXRpb24tdGVzdC1vdHAtcGVwcGVyLWtleS0wMTIzNDU2Nzg5",
                "OTP_DELIVERY=DEV_RESPONSE",
                "OTP_FIXED_CODE=",
                "MERCHANT_AUTO_APPROVE=false",
                "ADMIN_BOOTSTRAP_MOBILE=" + AbstractPostgresIT.ADMIN_MOBILE,
                "ADMIN_BOOTSTRAP_PASSWORD=" + AbstractPostgresIT.ADMIN_PASSWORD,
                "app.security.password-strength=4"
        })
@ExtendWith(TestDatabaseAvailableCondition.class)
public abstract class AbstractPostgresIT {

    protected static final String ADMIN_MOBILE = "9000000001";
    protected static final String ADMIN_PASSWORD = "Admin12345";
    protected static final String PASSWORD = "Secret123";

    protected static final String DB_URL;
    protected static final String DB_USER;
    protected static final String DB_PASSWORD;

    /** Schema fingerprint taken before any Spring context starts. */
    protected static final String BASELINE_FINGERPRINT;

    static {
        TestDatabase.Connection database = TestDatabase.get();
        DB_URL = database.url();
        DB_USER = database.username();
        DB_PASSWORD = database.password();
        BASELINE_FINGERPRINT = SchemaFingerprint.of(DB_URL, DB_USER, DB_PASSWORD);
    }

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> DB_URL);
        registry.add("spring.datasource.username", () -> DB_USER);
        registry.add("spring.datasource.password", () -> DB_PASSWORD);
    }

    @Value("${local.server.port}")
    protected int port;

    protected static final ParameterizedTypeReference<Map<String, Object>> JSON_MAP = new ParameterizedTypeReference<>() {
    };

    protected RestClient client() {
        return RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    protected ResponseEntity<Map<String, Object>> get(String path, String token) {
        RestClient.RequestHeadersSpec<?> spec = client().get().uri(path);
        if (token != null) {
            spec = spec.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        return spec.retrieve().onStatus(status -> true, (request, response) -> { }).toEntity(JSON_MAP);
    }

    protected ResponseEntity<Map<String, Object>> send(String method, String path, Object body, String token) {
        RestClient.RequestBodySpec spec = client().method(org.springframework.http.HttpMethod.valueOf(method)).uri(path);
        if (token != null) {
            spec = spec.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        if (body != null) {
            spec = spec.body(body);
        }
        return spec.retrieve().onStatus(status -> true, (request, response) -> { }).toEntity(JSON_MAP);
    }

    protected ResponseEntity<Map<String, Object>> post(String path, Object body) {
        return send("POST", path, body, null);
    }

    @SuppressWarnings("unchecked")
    protected static Map<String, Object> data(ResponseEntity<Map<String, Object>> response) {
        return (Map<String, Object>) response.getBody().get("data");
    }

    protected static String message(ResponseEntity<Map<String, Object>> response) {
        return (String) response.getBody().get("message");
    }

    /** A random, valid Indian mobile number, so tests never collide on rate limits or uniqueness. */
    protected static String randomMobile() {
        return "9" + String.format("%09d", ThreadLocalRandom.current().nextLong(1_000_000_000L));
    }

    // ---- shared flows ---------------------------------------------------------------------------------------

    protected String otp(String mobile, String purpose) {
        ResponseEntity<Map<String, Object>> response = post("/api/v1/auth/otp/request",
                Map.of("mobileNumber", mobile, "purpose", purpose));
        return response.getStatusCode().is2xxSuccessful() ? (String) data(response).get("devOtp") : null;
    }

    /** Registers a customer and returns the access token. */
    protected String signUpCustomer(String mobile, String firstName) {
        ResponseEntity<Map<String, Object>> response = post("/api/v1/auth/register/customer", Map.of(
                "mobileNumber", mobile, "otp", otp(mobile, "REGISTER"), "password", PASSWORD, "firstName", firstName));
        if (response.getStatusCode().value() != 201) {
            throw new AssertionError("customer registration failed: " + response.getBody());
        }
        return (String) data(response).get("accessToken");
    }

    /** Registers a merchant owner + business; returns the response data (session + merchant). */
    protected Map<String, Object> signUpMerchant(String mobile, String businessName) {
        Map<String, Object> business = new java.util.HashMap<>();
        business.put("businessName", businessName);
        business.put("categoryCode", "SALON");
        business.put("address", Map.of("addressLine1", "12 MG Road", "city", "Pune", "state", "Maharashtra",
                "pincode", "411001", "latitude", new java.math.BigDecimal("18.5204303"),
                "longitude", new java.math.BigDecimal("73.8567437")));
        ResponseEntity<Map<String, Object>> response = post("/api/v1/auth/register/merchant", Map.of(
                "mobileNumber", mobile, "otp", otp(mobile, "REGISTER"), "password", PASSWORD,
                "firstName", "Owner", "business", business));
        if (response.getStatusCode().value() != 201) {
            throw new AssertionError("merchant registration failed: " + response.getBody());
        }
        return data(response);
    }

    @SuppressWarnings("unchecked")
    protected static String tokenOf(Map<String, Object> merchantRegistration) {
        return (String) ((Map<String, Object>) merchantRegistration.get("session")).get("accessToken");
    }

    @SuppressWarnings("unchecked")
    protected static long merchantIdOf(Map<String, Object> merchantRegistration) {
        return ((Number) ((Map<String, Object>) merchantRegistration.get("merchant")).get("id")).longValue();
    }

    protected ResponseEntity<Map<String, Object>> signIn(String path, String mobile, String password) {
        return post(path, Map.of("mobileNumber", mobile, "password", password));
    }

    protected String adminToken() {
        ResponseEntity<Map<String, Object>> response = signIn("/api/v1/auth/login", ADMIN_MOBILE, ADMIN_PASSWORD);
        if (response.getStatusCode().value() != 200) {
            throw new AssertionError("admin login failed: " + response.getBody());
        }
        return (String) data(response).get("accessToken");
    }

    protected ResponseEntity<Map<String, Object>> setMerchantStatus(long merchantId, String status, String token) {
        return send("PATCH", "/api/v1/admin/merchants/" + merchantId + "/status", Map.of("status", status), token);
    }

    protected static Connection jdbc() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
    }

    protected static long queryLong(String sql, Object... params) throws SQLException {
        try (Connection connection = jdbc(); PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                statement.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    protected static int update(String sql, Object... params) throws SQLException {
        try (Connection connection = jdbc(); PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                statement.setObject(i + 1, params[i]);
            }
            return statement.executeUpdate();
        }
    }
}
