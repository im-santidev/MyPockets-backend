package io.github.imsantidev.mypockets.auth.service.impl;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import io.github.imsantidev.mypockets.auth.dto.LoginRequest;
import io.github.imsantidev.mypockets.auth.dto.RegisterRequest;
import io.github.imsantidev.mypockets.auth.service.IAuthService;
import io.github.imsantidev.mypockets.auth.service.ITokenService;
import io.github.imsantidev.mypockets.core.config.exception.MPException;
import io.github.imsantidev.mypockets.user.entity.UserEntity;
import io.github.imsantidev.mypockets.user.service.IUserCommandService;
import io.github.imsantidev.mypockets.user.service.IUserQueryService;

@Service
public class AuthService implements IAuthService {

    private final IUserCommandService userCommandService;
    private final IUserQueryService userQueryService;
    private final ITokenService tokenService;
    private final PasswordEncoder passwordEncoder;
    //Hash compared when the email does not exist, so the response takes as long as with a real account.
    private final String dummyPasswordHash;

    public AuthService(IUserCommandService userCommandService, IUserQueryService userQueryService,
            ITokenService tokenService, PasswordEncoder passwordEncoder) {
        this.userCommandService = userCommandService;
        this.userQueryService = userQueryService;
        this.tokenService = tokenService;
        this.passwordEncoder = passwordEncoder;
        this.dummyPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    /**
     * Creates the account of a new user, who does not need to change the password because they chose it.
     */
    @Override
    public UserEntity register(RegisterRequest request) {
        return userCommandService.create(
                request.firstName(), request.lastName(), request.email(), request.password(), false);
    }

    /**
     * Verifies the credentials and issues an access token. Every failure throws the same error, to avoid
     * revealing whether the account exists, is locked or is inactive.
     */
    @Override
    public Jwt login(LoginRequest request) {
        Optional<UserEntity> user = userQueryService.findByEmail(request.email());
        String passwordHash = user.map(UserEntity::getPasswordHash).orElse(dummyPasswordHash);
        // Always compared first, so the response time does not depend on the account
        boolean passwordMatches = passwordEncoder.matches(request.password(), passwordHash);

        return user
                .filter(found -> passwordMatches && canLogIn(found))
                .map(tokenService::issueAccessToken)
                .orElseThrow(() -> new MPException("error.authorization.badCredentials", HttpStatus.UNAUTHORIZED));
    }

    @Override
    public UserEntity getCurrentUser(UUID userOid) {
        return userQueryService.findByOid(userOid);
    }

    private boolean canLogIn(UserEntity user) {
        boolean locked = user.getLockedUntil() != null && user.getLockedUntil().isAfter(Instant.now());
        return user.isActive() && !locked;
    }
}
