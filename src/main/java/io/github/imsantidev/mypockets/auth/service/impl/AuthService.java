package io.github.imsantidev.mypockets.auth.service.impl;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import io.github.imsantidev.mypockets.auth.dto.ChangePasswordRequest;
import io.github.imsantidev.mypockets.auth.dto.LoginRequest;
import io.github.imsantidev.mypockets.auth.dto.RegisterRequest;
import io.github.imsantidev.mypockets.auth.service.IAuthService;
import io.github.imsantidev.mypockets.auth.service.ISessionService;
import io.github.imsantidev.mypockets.auth.service.TokenPair;
import io.github.imsantidev.mypockets.category.service.ICategoryCommandService;
import io.github.imsantidev.mypockets.core.config.exception.MPException;
import io.github.imsantidev.mypockets.user.entity.UserEntity;
import io.github.imsantidev.mypockets.user.service.IUserCommandService;
import io.github.imsantidev.mypockets.user.service.IUserQueryService;

@Service
public class AuthService implements IAuthService {

    private final IUserCommandService userCommandService;
    private final IUserQueryService userQueryService;
    private final ISessionService sessionService;
    private final ICategoryCommandService categoryCommandService;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate transactionTemplate;
    //Hash compared when the email does not exist, so the response takes as long as with a real account.
    private final String dummyPasswordHash;

    public AuthService(IUserCommandService userCommandService, IUserQueryService userQueryService,
            ISessionService sessionService, ICategoryCommandService categoryCommandService,
            PasswordEncoder passwordEncoder, TransactionTemplate transactionTemplate) {
        this.userCommandService = userCommandService;
        this.userQueryService = userQueryService;
        this.sessionService = sessionService;
        this.categoryCommandService = categoryCommandService;
        this.passwordEncoder = passwordEncoder;
        this.transactionTemplate = transactionTemplate;
        this.dummyPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    /**
     * Creates the account of a new user, who does not need to change the password because they chose it.
     * The starter categories are saved in the same transaction, so a user never exists without them.
     */
    @Override
    public UserEntity register(RegisterRequest request) {
        return transactionTemplate.execute(status -> {
            UserEntity user = userCommandService.create(
                    request.firstName(), request.lastName(), request.email(), request.password(), false);
            categoryCommandService.createDefaults(user.getOid());
            return user;
        });
    }

    /**
     * Verifies the credentials and opens a session. Every failure throws the same error, to avoid
     * revealing whether the account exists, is locked or is inactive.
     */
    @Override
    public TokenPair login(LoginRequest request) {
        Optional<UserEntity> user = userQueryService.findByEmail(request.email());
        String passwordHash = user.map(UserEntity::getPasswordHash).orElse(dummyPasswordHash);
        // Always compared first, so the response time does not depend on the account
        boolean passwordMatches = passwordEncoder.matches(request.password(), passwordHash);

        if (!passwordMatches) {
            user.ifPresent(found -> userCommandService.registerFailedAttempt(found.getOid()));
        }

        return user
                .filter(found -> passwordMatches && found.isActive())
                .filter(found -> userCommandService.registerSuccessfulAttempt(found.getOid()))
                .map(sessionService::open)
                .orElseThrow(() -> new MPException("error.authorization.badCredentials", HttpStatus.UNAUTHORIZED));
    }

    /**
     * Returns the user of the current token. If the account no longer exists, the token is useless and
     * the client must log in again, so the error is a 401 instead of a 404.
     */
    @Override
    public UserEntity getCurrentUser(UUID userOid) {
        try {
            return userQueryService.findByOid(userOid);
        } catch (MPException ex) {
            if (ex.getStatus() == HttpStatus.NOT_FOUND) {
                throw new MPException("error.authentication.required", HttpStatus.UNAUTHORIZED);
            }
            throw ex;
        }
    }

    /**
     * Changes the password of the current user and closes every session. A wrong current password counts
     * as a failed attempt, so a stolen access token cannot be used to guess it.
     */
    @Override
    public void changePassword(UUID userOid, ChangePasswordRequest request) {
        UserEntity user = getCurrentUser(userOid);
        // Checked before the password, so a locked account never reveals whether it was correct
        if (user.isLocked(Instant.now())) {
            throw tooManyAttempts();
        }
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            userCommandService.registerFailedAttempt(userOid);
            throw new MPException("error.user.currentPasswordIncorrect", HttpStatus.BAD_REQUEST);
        }
        if (!userCommandService.registerSuccessfulAttempt(userOid)) {
            throw tooManyAttempts();
        }
        if (request.newPassword().equals(request.currentPassword())) {
            throw new MPException("error.user.passwordUnchanged", HttpStatus.BAD_REQUEST);
        }

        // Both changes are saved together, so an old session never survives the new password
        transactionTemplate.executeWithoutResult(status -> {
            userCommandService.changePassword(userOid, request.newPassword());
            sessionService.closeAll(userOid);
        });
    }

    private static MPException tooManyAttempts() {
        return new MPException("error.authentication.tooManyAttempts", HttpStatus.TOO_MANY_REQUESTS);
    }
}
