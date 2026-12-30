package io.github.imsantidev.mypockets.core.config;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import io.github.imsantidev.mypockets.core.properties.JwtProperties;

/**
 * Defines how the access tokens are signed, verified and converted into the authenticated user.
 */
@Configuration
public class JwtConfig {

    /**
     * Claim that holds the user role, without the {@code ROLE_} prefix.
     */
    public static final String ROLE_CLAIM = "role";

    /**
     * Claim that tells whether the user must change the password before using the rest of the API.
     */
    public static final String MUST_CHANGE_PASSWORD_CLAIM = "mustChangePassword";

    private static final int MIN_SECRET_BYTES = 32;
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final String AUTHORITY_PREFIX = "ROLE_";

    private final SecretKey secretKey;

    public JwtConfig(JwtProperties jwtProperties) {
        this.secretKey = createSecretKey(jwtProperties.secret());
    }

    @Bean
    public JwtEncoder jwtEncoder() {
        return new NimbusJwtEncoder(new ImmutableSecret<>(secretKey));
    }

    /**
     * Accepts only HS256 tokens. There is no clock skew because the same server issues and verifies them.
     */
    @Bean
    public JwtDecoder jwtDecoder() {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(secretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithValidators(new JwtTimestampValidator(Duration.ZERO)));
        return decoder;
    }

    /**
     * Converts the role of the token into an authority. This is the only place that adds the prefix
     * required by {@code hasRole}.
     */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();
        authoritiesConverter.setAuthoritiesClaimName(ROLE_CLAIM);
        authoritiesConverter.setAuthorityPrefix(AUTHORITY_PREFIX);

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);
        return converter;
    }

    /**
     * Creates the signing key. HS256 needs at least 256 bits, so a missing or short secret stops the startup.
     */
    private static SecretKey createSecretKey(String secret) {
        byte[] bytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("MP_JWT_SECRET must be set and have at least " + MIN_SECRET_BYTES + " bytes");
        }
        return new SecretKeySpec(bytes, HMAC_ALGORITHM);
    }
}
