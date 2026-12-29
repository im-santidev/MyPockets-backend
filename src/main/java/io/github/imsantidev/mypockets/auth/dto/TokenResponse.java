package io.github.imsantidev.mypockets.auth.dto;

import java.time.Duration;

import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Tokens returned after a successful login.
 *
 * @param accessToken token to send in the {@code Authorization} header
 * @param tokenType prefix of the token in the header, always {@code Bearer}
 * @param expiresIn seconds until the access token expires
 */
public record TokenResponse(
        String accessToken,
        String tokenType,
        long expiresIn) {

    private static final String BEARER = "Bearer";

    public static TokenResponse fromJwt(Jwt accessToken) {
        long expiresIn = Duration.between(accessToken.getIssuedAt(), accessToken.getExpiresAt()).toSeconds();
        return new TokenResponse(accessToken.getTokenValue(), BEARER, expiresIn);
    }

    /**
     * Leaves the values out, since Spring may log the response body and it contains the token.
     */
    @Override
    public String toString() {
        return "TokenResponse[hidden]";
    }
}
