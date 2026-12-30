package io.github.imsantidev.mypockets.core.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import io.github.imsantidev.mypockets.core.config.exception.SecurityErrorHandler;
import io.github.imsantidev.mypockets.core.properties.CorsProperties;
import jakarta.servlet.DispatcherType;
import lombok.RequiredArgsConstructor;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityRESTConfig {

    private final SecurityErrorHandler securityErrorHandler;
    private final CorsProperties corsProperties;
    private final JwtAuthenticationConverter jwtAuthenticationConverter;
    private final PasswordChangeAuthorizationManager passwordChangeAuthorizationManager;

    /**
     * Defines the security rules applied to every HTTP request.
     * <ul>
     *   <li>Disables CSRF protection, since the API does not use cookies for authentication.</li>
     *   <li>Applies the CORS rules defined in {@link #corsConfigurationSource()}.</li>
     *   <li>Allows public access to {@code GET /app/version}, {@code POST /auth/register},
     *       {@code POST /auth/login} and {@code POST /auth/refresh}; any other endpoint requires authentication.</li>
     *   <li>Limits users who must change their password to {@code PUT /auth/password}, {@code GET /auth/me}
     *       and {@code POST /auth/logout}, besides the public endpoints.</li>
     *   <li>Authenticates requests with the JWT sent in the {@code Authorization} header.</li>
     *   <li>Allows internal error dispatches, so the original error status is not replaced by a 401.
     *       Direct requests to {@code /error} still require authentication.</li>
     *   <li>Returns 401 and 403 errors with the same format as the rest of the API.</li>
     *   <li>Uses a stateless policy, so no HTTP session is created or used to store the user.</li>
     * </ul>
     *
     * @param http the {@link HttpSecurity} object used to build the rules
     * @return the configured {@link SecurityFilterChain}
     * @throws Exception if the security configuration cannot be built
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .cors(Customizer.withDefaults())
            .authorizeHttpRequests(auth -> {
                auth.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll();
                auth.requestMatchers(HttpMethod.GET, "/app/version").permitAll();
                auth.requestMatchers(HttpMethod.POST, "/auth/register").permitAll();
                auth.requestMatchers(HttpMethod.POST, "/auth/login").permitAll();
                auth.requestMatchers(HttpMethod.POST, "/auth/refresh").permitAll();
                auth.requestMatchers(HttpMethod.PUT, "/auth/password").authenticated();
                auth.requestMatchers(HttpMethod.GET, "/auth/me").authenticated();
                auth.requestMatchers(HttpMethod.POST, "/auth/logout").authenticated();
                auth.anyRequest().access(passwordChangeAuthorizationManager);
            }
            )
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
                .authenticationEntryPoint(securityErrorHandler)
                .accessDeniedHandler(securityErrorHandler)
            )
            .exceptionHandling(errors -> errors
                .authenticationEntryPoint(securityErrorHandler)
                .accessDeniedHandler(securityErrorHandler)
            )
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            );
        return http.build();
    }

    /**
     * Allows only the configured origins. Credentials stay disabled because the API does not use cookies.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(corsProperties.allowedOrigins());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE"));
        configuration.setAllowedHeaders(List.of(
                HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE, HttpHeaders.ACCEPT_LANGUAGE,
                UserTimeZone.HEADER));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}