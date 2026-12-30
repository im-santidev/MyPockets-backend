package io.github.imsantidev.mypockets.auth.service;

import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Tokens of an open session.
 *
 * @param accessToken signed token that authenticates each request
 * @param refreshToken plain refresh token, only available when it is issued
 */
public record TokenPair(Jwt accessToken, String refreshToken) {

    /**
     * Leaves the values out, so the tokens never reach the logs.
     */
    @Override
    public String toString() {
        return "TokenPair[hidden]";
    }
}
