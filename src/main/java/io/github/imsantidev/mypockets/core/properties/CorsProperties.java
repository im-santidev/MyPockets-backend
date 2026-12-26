package io.github.imsantidev.mypockets.core.properties;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Pattern;

/**
 * Web origins allowed to call the API from a browser. An empty list allows none.
 *
 * @param allowedOrigins exact origins such as {@code https://example.com}, without wildcards or trailing slash
 */
@Validated
@ConfigurationProperties(prefix = "app.cors")
public record CorsProperties(
    @DefaultValue List<@Pattern(regexp = "https?://[^*/\\s]+") String> allowedOrigins
) {
}
