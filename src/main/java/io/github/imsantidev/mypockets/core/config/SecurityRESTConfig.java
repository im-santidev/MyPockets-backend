package io.github.imsantidev.mypockets.core.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityRESTConfig {

    /**
     * Defines the security rules applied to every HTTP request.
     * <ul>
     *   <li>Disables CSRF protection, since the API does not use cookies for authentication.</li>
     *   <li>Allows public access to {@code /app/**}; any other endpoint requires authentication.</li>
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
            .authorizeHttpRequests(auth -> {
                auth.requestMatchers("/app/**").permitAll();
                auth.anyRequest().authenticated();
            }
            )
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            );
        return http.build();
    }
}