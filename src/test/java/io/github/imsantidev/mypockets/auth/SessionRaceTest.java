package io.github.imsantidev.mypockets.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import io.github.imsantidev.mypockets.auth.service.ISessionService;
import io.github.imsantidev.mypockets.support.ApiResponse;
import io.github.imsantidev.mypockets.support.IntegrationTest;
import io.github.imsantidev.mypockets.support.TestUser;
import io.github.imsantidev.mypockets.user.service.IUserCommandService;
import jakarta.persistence.EntityManager;

/**
 * Closing every session must also close the ones renewed at the same time. An outer transaction holds the
 * refresh just before its commit, which reproduces the race every time.
 */
class SessionRaceTest extends IntegrationTest {

    @Autowired
    private ISessionService sessionService;
    @Autowired
    private TransactionTemplate transactionTemplate;
    @Autowired
    private IUserCommandService userCommandService;
    @Autowired
    private EntityManager entityManager;

    @Test
    void sessionRenewedDuringAPasswordChangeDoesNotSurvive() throws Exception {
        TestUser user = newUser();
        assertRenewedSessionIsClosed(user, user.refreshToken(), () -> user.put("/auth/password",
                Map.of("currentPassword", PASSWORD, "newPassword", "Qa-password-2")).expect(204));
    }

    @Test
    void sessionRenewedDuringAReuseDetectionDoesNotSurvive() throws Exception {
        TestUser user = newUser();
        String current = refresh(user.refreshToken()).expect(200).text("refreshToken");
        assertRenewedSessionIsClosed(user, current, () -> refresh(user.refreshToken()).expect(401));
    }

    /**
     * The login checks the old password before the change is saved, so it must check it again afterwards.
     */
    @Test
    void loginWithTheOldPasswordDuringAPasswordChangeIsRejected() throws Exception {
        TestUser user = newUser();
        UUID userOid = jdbc.queryForObject("select oid from users where email = ?", UUID.class, user.email());
        CompletableFuture<ApiResponse> login = transactionTemplate.execute(status -> {
            userCommandService.changePassword(userOid, "Qa-password-2");
            sessionService.closeAll(userOid);
            entityManager.flush();
            CompletableFuture<ApiResponse> request = CompletableFuture.supplyAsync(
                    () -> login(user.email(), PASSWORD));
            waitUntilBlocked(request);
            return request;
        });
        assertThat(login.get().status()).as("status of the login with the old password").isEqualTo(401);
        login(user.email(), "Qa-password-2").expect(200);
    }

    @SuppressWarnings("unchecked")
    private void assertRenewedSessionIsClosed(TestUser user, String token,
            java.util.function.Supplier<ApiResponse> closeAll) throws Exception {
        CompletableFuture<ApiResponse>[] closing = new CompletableFuture[1];
        String renewed = transactionTemplate.execute(status -> {
            String next = sessionService.refresh(token).refreshToken();
            closing[0] = CompletableFuture.supplyAsync(closeAll);
            waitUntilBlocked(closing[0]);
            return next;
        });
        closing[0].get();
        assertThat(refresh(renewed).status())
                .as("status when renewing a session of %s that should be closed", user.email())
                .isEqualTo(401);
    }

    /**
     * Waits until the other request needs a row locked by this transaction, or has finished.
     */
    private void waitUntilBlocked(CompletableFuture<?> request) {
        for (int i = 0; i < 100 && !request.isDone(); i++) {
            Integer blocked = jdbc.queryForObject("select count(*) from pg_stat_activity "
                    + "where pg_backend_pid() = any(pg_blocking_pids(pid))", Integer.class);
            if (blocked != null && blocked > 0) {
                return;
            }
            try {
                Thread.sleep(50);
            } catch (InterruptedException ex) {
                throw new IllegalStateException(ex);
            }
        }
    }
}
