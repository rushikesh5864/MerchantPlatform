package com.merchantplatform.identity;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.merchantplatform.support.AbstractPostgresIT;
import com.merchantplatform.support.SchemaFingerprint;

/**
 * Phase 2 end-to-end: OTP, registration, login, JWT, profile, password change/reset, rate limits and audit.
 */
class AuthFlowIT extends AbstractPostgresIT {

    private static final String PASSWORD = "Secret123";

    // ---- registration ---------------------------------------------------------------------------------

    @Test
    void customerRegistersAndReadsOwnProfile() throws SQLException {
        String mobile = randomMobile();

        ResponseEntity<Map<String, Object>> registered = register(mobile, PASSWORD, "Asha", "asha" + mobile + "@example.com");

        assertThat(registered.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Map<String, Object> body = data(registered);
        assertThat(body.get("tokenType")).isEqualTo("Bearer");
        String token = (String) body.get("accessToken");

        ResponseEntity<Map<String, Object>> me = get("/api/v1/me", token);
        assertThat(me.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> profile = data(me);
        assertThat(profile.get("mobileNumber")).isEqualTo("+91" + mobile);
        assertThat(profile.get("firstName")).isEqualTo("Asha");
        assertThat(profile.get("type")).isEqualTo("CUSTOMER");
        assertThat(profile.get("roles")).isEqualTo(List.of("CUSTOMER"));
        assertThat((String) profile.get("customerCode")).startsWith("CU");
        assertThat(profile).doesNotContainKey("passwordHash");

        long userId = ((Number) profile.get("id")).longValue();
        assertThat(queryLong("SELECT count(*) FROM app.customers WHERE user_id = ?", userId)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.audit_logs WHERE user_id = ? AND action = 'USER_REGISTERED'", userId))
                .isEqualTo(1);
        // Password stored as BCrypt, never in clear text.
        assertThat(queryLong("SELECT count(*) FROM app.identity_users WHERE id = ? AND password_hash LIKE '$2%'", userId))
                .isEqualTo(1);
    }

    @Test
    void registeredMobileCannotRequestRegistrationOtpAgain() {
        String mobile = randomMobile();
        register(mobile, PASSWORD, "Ravi", null);

        ResponseEntity<Map<String, Object>> otp = requestOtp(mobile, "REGISTER");

        assertThat(otp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(message(otp)).isEqualTo("Mobile number is already registered");
    }

    @Test
    void wrongOtpIsRejectedAndTheCodeLocksAfterFiveAttempts() {
        String mobile = randomMobile();
        String realOtp = (String) data(requestOtp(mobile, "REGISTER")).get("devOtp");
        String wrongOtp = realOtp.equals("000000") ? "111111" : "000000";

        for (int i = 0; i < 5; i++) {
            ResponseEntity<Map<String, Object>> attempt = post("/api/v1/auth/register/customer",
                    registration(mobile, wrongOtp, PASSWORD, "Meera", null));
            assertThat(attempt.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertThat(message(attempt)).isEqualTo("Invalid or expired OTP");
        }

        ResponseEntity<Map<String, Object>> withRealOtp = post("/api/v1/auth/register/customer",
                registration(mobile, realOtp, PASSWORD, "Meera", null));
        assertThat(withRealOtp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void weakPasswordFailsValidation() {
        String mobile = randomMobile();
        String otp = (String) data(requestOtp(mobile, "REGISTER")).get("devOtp");

        ResponseEntity<Map<String, Object>> response = post("/api/v1/auth/register/customer",
                registration(mobile, otp, "short", "Neha", null));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(response)).isEqualTo("Validation failed");
    }

    // ---- login and tokens -------------------------------------------------------------------------------

    @Test
    void loginSucceedsWithCorrectPasswordInAnyMobileFormat() {
        String mobile = randomMobile();
        register(mobile, PASSWORD, "Kiran", null);

        ResponseEntity<Map<String, Object>> login = login("+91 " + mobile.substring(0, 5) + " " + mobile.substring(5), PASSWORD);

        assertThat(login.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat((String) data(login).get("accessToken")).isNotBlank();
    }

    @Test
    void wrongPasswordAndUnknownMobileGiveTheSame401() {
        String mobile = randomMobile();
        register(mobile, PASSWORD, "Arjun", null);

        ResponseEntity<Map<String, Object>> wrongPassword = login(mobile, "Wrong1234");
        ResponseEntity<Map<String, Object>> unknownMobile = login(randomMobile(), PASSWORD);

        assertThat(wrongPassword.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(unknownMobile.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(message(wrongPassword)).isEqualTo(message(unknownMobile));
    }

    @Test
    void tooManyFailedLoginsAreBlocked() {
        String mobile = randomMobile();
        register(mobile, PASSWORD, "Dev", null);
        for (int i = 0; i < 5; i++) {
            assertThat(login(mobile, "Wrong1234").getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        }

        ResponseEntity<Map<String, Object>> blocked = login(mobile, PASSWORD);

        assertThat(blocked.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    @Test
    void inactiveUserCannotLoginAndExistingTokenStopsWorking() throws SQLException {
        String mobile = randomMobile();
        String token = (String) data(register(mobile, PASSWORD, "Sana", null)).get("accessToken");
        update("UPDATE app.identity_users SET status = 'INACTIVE' WHERE mobile_number = ?", "+91" + mobile);

        ResponseEntity<Map<String, Object>> login = login(mobile, PASSWORD);
        ResponseEntity<Map<String, Object>> me = get("/api/v1/me", token);

        assertThat(login.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(message(login)).isEqualTo("Account is not active");
        assertThat(me.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(message(me)).isEqualTo("Account is not active");
    }

    @Test
    void invalidOrMissingTokenReturns401() {
        ResponseEntity<Map<String, Object>> missing = get("/api/v1/me", null);
        ResponseEntity<Map<String, Object>> garbage = get("/api/v1/me", "not.a.jwt");

        assertThat(missing.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(garbage.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(message(garbage)).isEqualTo("Invalid or expired access token");
    }

    // ---- profile and passwords --------------------------------------------------------------------------

    @Test
    void profileUpdateChangesNameEverywhereAndIsAudited() throws SQLException {
        String mobile = randomMobile();
        Map<String, Object> registered = data(register(mobile, PASSWORD, "Old", null));
        String token = (String) registered.get("accessToken");

        ResponseEntity<Map<String, Object>> updated = send("PATCH", "/api/v1/me",
                Map.of("firstName", "New", "lastName", "Name"), token);

        assertThat(updated.getStatusCode()).isEqualTo(HttpStatus.OK);
        long userId = ((Number) data(updated).get("id")).longValue();
        assertThat(queryLong("SELECT count(*) FROM app.customers WHERE user_id = ? AND name = 'New Name'", userId)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.audit_logs WHERE user_id = ? AND action = 'PROFILE_UPDATED'", userId))
                .isEqualTo(1);
    }

    @Test
    void passwordChangeRequiresTheCurrentPassword() {
        String mobile = randomMobile();
        String token = (String) data(register(mobile, PASSWORD, "Lata", null)).get("accessToken");

        ResponseEntity<Map<String, Object>> wrongCurrent = send("PUT", "/api/v1/me/password",
                Map.of("currentPassword", "Nope12345", "newPassword", "Better456"), token);
        ResponseEntity<Map<String, Object>> changed = send("PUT", "/api/v1/me/password",
                Map.of("currentPassword", PASSWORD, "newPassword", "Better456"), token);

        assertThat(wrongCurrent.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(changed.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(login(mobile, PASSWORD).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(login(mobile, "Better456").getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void passwordResetWithOtp() {
        String mobile = randomMobile();
        register(mobile, PASSWORD, "Omar", null);
        String otp = (String) data(requestOtp(mobile, "RESET_PASSWORD")).get("devOtp");

        ResponseEntity<Map<String, Object>> reset = post("/api/v1/auth/password/reset",
                Map.of("mobileNumber", mobile, "otp", otp, "newPassword", "Reset7890"));

        assertThat(reset.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(login(mobile, "Reset7890").getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void resetOtpForUnknownMobileRevealsNothingAndIssuesNothing() throws SQLException {
        String mobile = randomMobile();

        ResponseEntity<Map<String, Object>> response = requestOtp(mobile, "RESET_PASSWORD");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(data(response).get("devOtp")).isNull();
        assertThat(queryLong("SELECT count(*) FROM app.identity_otp_verifications WHERE mobile_number = ?", "+91" + mobile))
                .isZero();
    }

    @Test
    void otpRequestsAreRateLimited() {
        String mobile = randomMobile();
        for (int i = 0; i < 5; i++) {
            assertThat(requestOtp(mobile, "REGISTER").getStatusCode()).isEqualTo(HttpStatus.OK);
        }

        assertThat(requestOtp(mobile, "REGISTER").getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    @Test
    void otpIsStoredOnlyAsHash() throws SQLException {
        String mobile = randomMobile();
        String otp = (String) data(requestOtp(mobile, "REGISTER")).get("devOtp");

        assertThat(queryLong("SELECT count(*) FROM app.identity_otp_verifications WHERE mobile_number = ? AND otp_hash = ?",
                "+91" + mobile, otp)).isZero();
        assertThat(queryLong("SELECT count(*) FROM app.identity_otp_verifications WHERE mobile_number = ? AND length(otp_hash) = 64",
                "+91" + mobile)).isEqualTo(1);
    }

    @Test
    void schemaIsStillUnchangedAfterAuthTraffic() {
        register(randomMobile(), PASSWORD, "Zoya", null);

        assertThat(SchemaFingerprint.of(DB_URL, DB_USER, DB_PASSWORD)).isEqualTo(BASELINE_FINGERPRINT);
    }

    // ---- helpers ------------------------------------------------------------------------------------------

    private ResponseEntity<Map<String, Object>> requestOtp(String mobile, String purpose) {
        return post("/api/v1/auth/otp/request", Map.of("mobileNumber", mobile, "purpose", purpose));
    }

    private ResponseEntity<Map<String, Object>> register(String mobile, String password, String firstName, String email) {
        String otp = (String) data(requestOtp(mobile, "REGISTER")).get("devOtp");
        ResponseEntity<Map<String, Object>> response = post("/api/v1/auth/register/customer",
                registration(mobile, otp, password, firstName, email));
        assertThat(response.getStatusCode()).as("registration of %s", mobile).isEqualTo(HttpStatus.CREATED);
        return response;
    }

    private ResponseEntity<Map<String, Object>> login(String mobile, String password) {
        return post("/api/v1/auth/login", Map.of("mobileNumber", mobile, "password", password));
    }

    private static Map<String, Object> registration(String mobile, String otp, String password, String firstName,
                                                    String email) {
        Map<String, Object> body = new HashMap<>();
        body.put("mobileNumber", mobile);
        body.put("otp", otp);
        body.put("password", password);
        body.put("firstName", firstName);
        if (email != null) {
            body.put("email", email);
        }
        return body;
    }
}
