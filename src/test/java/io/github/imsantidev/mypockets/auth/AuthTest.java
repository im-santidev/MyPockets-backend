package io.github.imsantidev.mypockets.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import io.github.imsantidev.mypockets.support.ApiResponse;
import io.github.imsantidev.mypockets.support.IntegrationTest;
import io.github.imsantidev.mypockets.support.TestUser;

@ExtendWith(OutputCaptureExtension.class)
class AuthTest extends IntegrationTest {

    private static final String NEW_PASSWORD = "Qa-password-2";

    @Autowired
    private JwtEncoder jwtEncoder;

    @Test
    void registrationNormalizesTheEmailAndIgnoresTheRole() {
        String email = newEmail();
        ApiResponse user = call("POST", "/auth/register", null, Map.of("firstName", "A", "lastName", "B",
                "email", email.toUpperCase(), "password", PASSWORD, "role", "ADMIN", "active", false)).expect(201);
        assertThat(user.text("email")).isEqualTo(email);
        assertThat(user.text("role")).isEqualTo("USER");
        assertThat(user.json().get("active").asBoolean()).isTrue();
        assertThat(user.body()).doesNotContainIgnoringCase("passwordHash").doesNotContain(PASSWORD);
        register(email, PASSWORD).expect(409);
        login("  " + email.toUpperCase() + " ", PASSWORD).expect(200);
    }

    @Test
    void passwordLimitIsMeasuredInBytes() {
        register(newEmail(), "a".repeat(7)).expect(400);
        register(newEmail(), "a".repeat(8)).expect(201);
        register(newEmail(), "a".repeat(72)).expect(201);
        register(newEmail(), "a".repeat(73)).expect(400);
        register(newEmail(), "ñ".repeat(36)).expect(201);
        register(newEmail(), "ñ".repeat(37)).expect(400);
    }

    @Test
    void failedLoginsNeverRevealTheReason() {
        TestUser locked = newUser();
        for (int i = 0; i < 5; i++) {
            login(locked.email(), "wrong").expect(401);
        }
        TestUser inactive = newUser();
        jdbc.update("update users set active = false where email = ?", inactive.email());

        String unknownMessage = login(newEmail(), PASSWORD).expect(401).message();
        assertThat(login(locked.email(), PASSWORD).expect(401).message()).isEqualTo(unknownMessage);
        assertThat(login(inactive.email(), PASSWORD).expect(401).message()).isEqualTo(unknownMessage);
    }

    @Test
    void lockEndsAndTheCountStartsAgain() {
        TestUser user = newUser();
        for (int i = 0; i < 4; i++) {
            login(user.email(), "wrong").expect(401);
        }
        login(user.email(), PASSWORD).expect(200);
        for (int i = 0; i < 5; i++) {
            login(user.email(), "wrong").expect(401);
        }
        login(user.email(), PASSWORD).expect(401);
        jdbc.update("update users set locked_until = now() - interval '1 second' where email = ?", user.email());
        login(user.email(), "wrong").expect(401);
        login(user.email(), PASSWORD).expect(200);
    }

    @Test
    void simultaneousWrongLoginsLockTheAccount() throws Exception {
        TestUser user = newUser();
        Callable<ApiResponse> wrong = () -> login(user.email(), "wrong");
        simultaneously(Stream.generate(() -> wrong).limit(8).toList()).forEach(response -> response.expect(401));
        login(user.email(), PASSWORD).expect(401);
    }

    @Test
    void refreshRotatesAndReuseClosesEverySession() {
        TestUser user = newUser();
        String otherSession = login(user.email(), PASSWORD).text("refreshToken");
        String second = refresh(user.refreshToken()).expect(200).text("refreshToken");
        assertThat(second).isNotEqualTo(user.refreshToken());
        refresh(user.refreshToken()).expect(401);
        refresh(second).expect(401);
        refresh(otherSession).expect(401);
    }

    @Test
    void onlyOneOfTheSimultaneousRefreshesSucceeds() throws Exception {
        TestUser user = newUser();
        Callable<ApiResponse> task = () -> refresh(user.refreshToken());
        List<Integer> statuses = simultaneously(Stream.generate(() -> task).limit(6).toList())
                .stream().map(ApiResponse::status).sorted().toList();
        assertThat(statuses).containsExactly(200, 401, 401, 401, 401, 401);
    }

    @Test
    void expiredRefreshTokenAndInactiveUserAreRejected() {
        TestUser expired = newUser();
        jdbc.update("update refresh_tokens set expires_at = now() where user_oid = "
                + "(select oid from users where email = ?)", expired.email());
        refresh(expired.refreshToken()).expect(401);
        TestUser inactive = newUser();
        jdbc.update("update users set active = false where email = ?", inactive.email());
        refresh(inactive.refreshToken()).expect(401);
    }

    @Test
    void logoutClosesOnlyTheOwnSession() {
        TestUser a = newUser();
        TestUser b = newUser();
        b.post("/auth/logout", Map.of("refreshToken", a.refreshToken())).expect(204);
        String renewed = refresh(a.refreshToken()).expect(200).text("refreshToken");
        a.post("/auth/logout", Map.of("refreshToken", renewed)).expect(204);
        refresh(renewed).expect(401);
    }

    @Test
    void passwordChangeClosesSessionsAndReplacesThePassword() {
        TestUser user = newUser();
        user.put("/auth/password", Map.of("currentPassword", "wrong", "newPassword", NEW_PASSWORD)).expect(400);
        user.put("/auth/password", Map.of("currentPassword", PASSWORD, "newPassword", PASSWORD)).expect(400);
        user.put("/auth/password", Map.of("currentPassword", PASSWORD, "newPassword", "short")).expect(400);
        user.put("/auth/password", Map.of("currentPassword", PASSWORD, "newPassword", NEW_PASSWORD)).expect(204);
        refresh(user.refreshToken()).expect(401);
        login(user.email(), PASSWORD).expect(401);
        login(user.email(), NEW_PASSWORD).expect(200);
    }

    @Test
    void wrongCurrentPasswordsLockTheAccount() {
        TestUser user = newUser();
        for (int i = 0; i < 5; i++) {
            user.put("/auth/password", Map.of("currentPassword", "wrong", "newPassword", NEW_PASSWORD)).expect(400);
        }
        user.put("/auth/password", Map.of("currentPassword", PASSWORD, "newPassword", NEW_PASSWORD)).expect(429);
    }

    @Test
    void userWhoMustChangeThePasswordIsLimited() {
        TestUser user = newUser();
        jdbc.update("update users set must_change_password = true where email = ?", user.email());
        String token = login(user.email(), PASSWORD).text("accessToken");
        get("/auth/me", token).expect(200);
        for (String url : List.of("/accounts", "/categories", "/transactions", "/balances", "/reports/summary")) {
            get(url, token).expect(403);
        }
    }

    @Test
    void invalidAccessTokensAreRejected() {
        TestUser user = newUser();
        String subject = get("/auth/me", user.token()).expect(200).text("oid");
        String[] parts = user.token().split("\\.");
        Base64.Encoder base64 = Base64.getUrlEncoder().withoutPadding();
        String adminClaims = base64.encodeToString(
                ("{\"sub\":\"" + subject + "\",\"role\":\"ADMIN\",\"exp\":4102444800}").getBytes());
        String noneHeader = base64.encodeToString("{\"alg\":\"none\"}".getBytes());
        Instant past = Instant.now().minusSeconds(60);
        String expired = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder().subject(subject).claim("role", "USER").issuedAt(past.minusSeconds(900))
                        .expiresAt(past).build())).getTokenValue();

        for (String token : List.of("x", "a.b.c", expired, noneHeader + "." + adminClaims + ".",
                noneHeader + "." + parts[1] + "." + parts[2], parts[0] + "." + adminClaims + "." + parts[2],
                parts[0] + "." + parts[1] + ".", user.refreshToken())) {
            get("/auth/me", token).expect(401);
        }
        get("/users", user.token()).expect(403);
    }

    @Test
    void simultaneousRegistrationsCreateOneUser() throws Exception {
        String email = newEmail();
        List<Callable<ApiResponse>> tasks = Stream.of(email, email.toUpperCase(), email, email.toUpperCase())
                .<Callable<ApiResponse>>map(value -> () -> register(value, PASSWORD)).toList();
        assertThat(simultaneously(tasks)).extracting(ApiResponse::status)
                .containsExactlyInAnyOrder(201, 409, 409, 409);
    }

    /**
     * The size is validated before {@code normalizeEmail}, and this letter takes two characters in lowercase.
     */
    @Test
    void emailThatGrowsInLowercaseIsNotAServerError() {
        String email = "İ".repeat(60) + (System.nanoTime() % 10000) + "@" + ("x".repeat(60) + ".").repeat(3) + "co";
        assertThat(email.length()).isLessThanOrEqualTo(254);
        assertThat(register(email, PASSWORD).status()).isLessThan(500);
    }

    @Test
    void logsNeverContainPasswordsOrTokens(CapturedOutput output) {
        TestUser user = newUser();
        String secret = "Secret-" + System.nanoTime();
        login(user.email(), secret);
        register("not-an-email", secret);
        call("POST", "/auth/login", null, "{\"email\":\"a\",\"password\":\"" + secret + "\"");
        user.put("/auth/password", Map.of("currentPassword", secret, "newPassword", "short"));
        refresh(user.refreshToken());
        refresh(user.refreshToken());
        get("/auth/me", user.token() + "x");
        assertThat(output.getAll()).doesNotContain(secret, user.token(), user.refreshToken(), PASSWORD);
    }
}
