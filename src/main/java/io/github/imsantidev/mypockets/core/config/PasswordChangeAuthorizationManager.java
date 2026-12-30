package io.github.imsantidev.mypockets.core.config;

import java.util.function.Supplier;

import org.springframework.security.authorization.AuthenticatedAuthorizationManager;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationResult;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;

import io.github.imsantidev.mypockets.core.config.exception.PasswordChangeRequiredException;

/**
 * Allows authenticated users, except those who still have to change their password.
 */
@Component
public class PasswordChangeAuthorizationManager implements AuthorizationManager<RequestAuthorizationContext> {

    private final AuthorizationManager<RequestAuthorizationContext> authenticated =
            AuthenticatedAuthorizationManager.authenticated();

    @Override
    public AuthorizationResult authorize(Supplier<? extends Authentication> authentication,
            RequestAuthorizationContext context) {
        AuthorizationResult result = authenticated.authorize(authentication, context);
        if (result != null && result.isGranted() && mustChangePassword(authentication.get())) {
            throw new PasswordChangeRequiredException();
        }
        return result;
    }

    private boolean mustChangePassword(Authentication authentication) {
        return authentication.getPrincipal() instanceof Jwt jwt
                && Boolean.TRUE.equals(jwt.getClaimAsBoolean(JwtConfig.MUST_CHANGE_PASSWORD_CLAIM));
    }
}
