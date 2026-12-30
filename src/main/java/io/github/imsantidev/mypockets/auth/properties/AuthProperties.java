package io.github.imsantidev.mypockets.auth.properties;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotNull;

/**
 * Settings of the user sessions.
 *
 * @param refreshTokenTtl how long a refresh token is valid
 */
@Validated
@ConfigurationProperties(prefix = "app.auth")
public record AuthProperties(
    @NotNull Duration refreshTokenTtl
) {
}
