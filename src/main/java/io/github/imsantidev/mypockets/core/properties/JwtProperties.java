package io.github.imsantidev.mypockets.core.properties;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotNull;

/**
 * Settings of the access tokens. The secret is validated in {@code JwtConfig} instead of here, because
 * Spring Boot prints the rejected value when a property is not valid.
 *
 * @param secret key used to sign and verify the tokens
 * @param accessTokenTtl how long an access token is valid
 */
@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
    String secret,
    @NotNull Duration accessTokenTtl
) {

    /**
     * Leaves the secret out, so it never reaches the logs.
     */
    @Override
    public String toString() {
        return "JwtProperties[accessTokenTtl=" + accessTokenTtl + "]";
    }
}
