package io.github.imsantidev.mypockets.auth.dto;

import java.time.Duration;

import org.springframework.security.oauth2.jwt.Jwt;

import io.github.imsantidev.mypockets.auth.service.TokenPair;

/**
 * Tokens returned when a session is opened or renewed.
 *
 * @param accessToken token to send in the {@code Authorization} header
 * @param tokenType prefix of the token in the header, always {@code Bearer}
 * @param expiresIn seconds until the access token expires
 * @param refreshToken single-use token that renews the session
 */
public record TokenResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        String refreshToken) {

    private static final String BEARER = "Bearer";

    public static TokenResponse fromTokenPair(TokenPair tokens) {
        Jwt accessToken = tokens.accessToken();
        long expiresIn = Duration.between(accessToken.getIssuedAt(), accessToken.getExpiresAt()).toSeconds();
        return new TokenResponse(accessToken.getTokenValue(), BEARER, expiresIn, tokens.refreshToken());
    }

    /**
     * Leaves the values out, since Spring may log the response body and it contains the tokens.
     */
    @Override
    public String toString() {
        return "TokenResponse[hidden]";
    }
}
