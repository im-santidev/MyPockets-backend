package io.github.imsantidev.mypockets.auth.service.impl;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.imsantidev.mypockets.auth.entity.RefreshTokenEntity;
import io.github.imsantidev.mypockets.auth.model.TokenPair;
import io.github.imsantidev.mypockets.auth.properties.AuthProperties;
import io.github.imsantidev.mypockets.auth.repository.RefreshTokenRepository;
import io.github.imsantidev.mypockets.auth.service.ISessionService;
import io.github.imsantidev.mypockets.auth.service.ITokenService;
import io.github.imsantidev.mypockets.core.config.exception.MPException;
import io.github.imsantidev.mypockets.user.entity.UserEntity;
import io.github.imsantidev.mypockets.user.service.IUserCommandService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Manages the user sessions. Each session is kept alive by a refresh token that is replaced on every use.
 * The user is always locked first, because deleting the tokens of a user does not see one that another
 * request is saving at the same time, and that session would stay open.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SessionService implements ISessionService {

    private static final int REFRESH_TOKEN_BYTES = 32;
    private static final String HASH_ALGORITHM = "SHA-256";

    private final RefreshTokenRepository refreshTokenRepository;
    private final ITokenService tokenService;
    private final IUserCommandService userCommandService;
    private final AuthProperties authProperties;
    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * Opens a session. The caller must have locked the user and checked the credentials after that.
     */
    @Transactional
    @Override
    public TokenPair open(UserEntity user) {
        return issueTokens(user, Instant.now());
    }

    /**
     * Replaces the refresh token and issues a new access token with the current role of the user.
     * A token that was already replaced may have been stolen, so using it again closes every session
     * of the user. That change must be saved even though the method fails, hence {@code noRollbackFor}.
     */
    @Transactional(noRollbackFor = MPException.class)
    @Override
    public TokenPair refresh(String refreshToken) {
        Instant now = Instant.now();
        RefreshTokenEntity current = findAndLock(refreshToken)
                .orElseThrow(SessionService::invalidSession);

        if (current.isRevoked()) {
            closeAllAfterReuse(current);
            throw invalidSession();
        }
        if (current.isExpired(now) || !current.getUser().isActive()) {
            throw invalidSession();
        }

        current.revoke(now);
        return issueTokens(current.getUser(), now);
    }

    /**
     * Closes the session of the given token. Unknown tokens and tokens of other users are ignored,
     * so the result never reveals whether a token exists.
     */
    @Transactional
    @Override
    public void close(UUID userOid, String refreshToken) {
        findAndLock(refreshToken)
                .filter(token -> token.getUser().getOid().equals(userOid))
                .ifPresent(token -> {
                    if (token.isRevoked()) {
                        closeAllAfterReuse(token);
                    } else {
                        refreshTokenRepository.delete(token);
                    }
                });
    }

    @Transactional
    @Override
    public void closeAll(UUID userOid) {
        userCommandService.lock(userOid);
        refreshTokenRepository.deleteAllByUserOid(userOid);
    }

    /**
     * Locks the owner of the token and then the token, which may have changed while waiting for the lock.
     */
    private Optional<RefreshTokenEntity> findAndLock(String refreshToken) {
        String tokenHash = hash(refreshToken);
        return refreshTokenRepository.findUserOidByTokenHash(tokenHash)
                .map(userCommandService::lock)
                .flatMap(user -> refreshTokenRepository.findByTokenHash(tokenHash));
    }

    private void closeAllAfterReuse(RefreshTokenEntity token) {
        UUID userOid = token.getUser().getOid();
        log.warn("Replaced refresh token used again, closing every session of user {}", userOid);
        refreshTokenRepository.deleteAllByUserOid(userOid);
    }

    private TokenPair issueTokens(UserEntity user, Instant now) {
        String refreshToken = generateRefreshToken();
        refreshTokenRepository.save(new RefreshTokenEntity(
                user, hash(refreshToken), now.plus(authProperties.refreshTokenTtl())));
        return new TokenPair(tokenService.issueAccessToken(user), refreshToken);
    }

    private String generateRefreshToken() {
        byte[] bytes = new byte[REFRESH_TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * Hashes a refresh token. A fast hash is enough because the token is random and cannot be guessed.
     */
    private static String hash(String refreshToken) {
        try {
            byte[] digest = MessageDigest.getInstance(HASH_ALGORITHM)
                    .digest(refreshToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(HASH_ALGORITHM + " is not available", ex);
        }
    }

    private static MPException invalidSession() {
        return new MPException("error.authentication.invalidSession", HttpStatus.UNAUTHORIZED);
    }
}
