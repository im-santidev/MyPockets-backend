package io.github.imsantidev.mypockets.core.config.exception;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import io.github.imsantidev.mypockets.core.config.i18n.I18nService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Converts the exceptions thrown by the controllers into a structured {@link ErrorResponse}.
 */
@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final I18nService i18nService;

    /**
     * Handles the application's own exceptions.
     */
    @ExceptionHandler(MPException.class)
    public ResponseEntity<ErrorResponse> handleMPException(MPException ex, HttpServletRequest request) {
        log.warn("MP error: {}", ex.getMessage());
        return build(ex.getStatus(), ex.getMessageKey(), request, Map.of(), ex.getMessageArgs());
    }

    /**
     * Handles validation errors in the request body, including one message per invalid field.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> details = new LinkedHashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            details.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
        }

        log.warn("Validation error: {}", details);
        return build(HttpStatus.BAD_REQUEST, "validation.request.invalid", request, details);
    }

    /**
     * Handles malformed request bodies and parameters of the wrong type.
     */
    @ExceptionHandler({ HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class })
    public ResponseEntity<ErrorResponse> handleBadRequest(Exception ex, HttpServletRequest request) {
        log.warn("Bad request: {}", ex.getMessage());
        return build(HttpStatus.BAD_REQUEST, "error.request.invalid", request, Map.of());
    }

    /**
     * Handles failed logins. Both cases share the same message to avoid revealing which accounts exist.
     */
    @ExceptionHandler({ BadCredentialsException.class, DisabledException.class })
    public ResponseEntity<ErrorResponse> handleAuthentication(Exception ex, HttpServletRequest request) {
        log.warn("Authentication error: {}", ex.getMessage());
        return build(HttpStatus.UNAUTHORIZED, "error.authorization.badCredentials", request, Map.of());
    }

    /**
     * Handles requests from users without permission to perform the action.
     */
    @ExceptionHandler(AuthorizationDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAuthorizationDenied(
            AuthorizationDeniedException ex, HttpServletRequest request) {
        log.warn("Authorization error: {}", ex.getMessage());
        return build(HttpStatus.FORBIDDEN, "error.authorization.denied", request, Map.of());
    }

    /**
     * Handles any other exception. Spring MVC client errors (404, 405, 415...) keep their own
     * status; everything else is returned as 500 without exposing internal details.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneralException(Exception ex, HttpServletRequest request) {
        if (ex instanceof org.springframework.web.ErrorResponse springError
                && springError.getStatusCode().is4xxClientError()) {
            log.warn("Request error: {}", ex.getMessage());
            HttpStatus status = HttpStatus.valueOf(springError.getStatusCode().value());
            return build(status, "error.request.invalid", request, Map.of());
        }

        log.error("Unexpected error", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "error.internal", request, Map.of());
    }

    /**
     * Builds the error response with the message translated from the given key.
     */
    private ResponseEntity<ErrorResponse> build(HttpStatus status, String messageKey,
            HttpServletRequest request, Map<String, String> details, Object... args) {
        return ResponseEntity.status(status).body(
                ErrorResponse.builder()
                        .message(i18nService.get(messageKey, args))
                        .status(status.value())
                        .error(status.getReasonPhrase())
                        .timestamp(Instant.now())
                        .path(request.getRequestURI())
                        .details(details)
                        .build());
    }
}