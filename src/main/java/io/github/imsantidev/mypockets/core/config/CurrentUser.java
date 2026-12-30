package io.github.imsantidev.mypockets.core.config;

import java.util.UUID;

import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Reads the data of the current user from the access token.
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    /**
     * Returns the {@code oid} of the user, stored as the subject of the token.
     */
    public static UUID oid(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
