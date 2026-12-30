package io.github.imsantidev.mypockets.core.config.exception;

import org.springframework.security.access.AccessDeniedException;

/**
 * Thrown when the user must change the password before using the requested endpoint.
 */
public class PasswordChangeRequiredException extends AccessDeniedException {

    public PasswordChangeRequiredException() {
        super("Password change required");
    }
}
