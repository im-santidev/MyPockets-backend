package io.github.imsantidev.mypockets.core.config.exception;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.apache.tomcat.util.http.InvalidParameterException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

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

    /**
     * PostgreSQL error codes caused by the request data: foreign key violation and unique violation.
     */
    private static final Set<String> CONFLICT_SQL_STATES = Set.of("23503", "23505");

    /**
     * PostgreSQL error codes of values that it cannot store or compare: text too long, date out of range
     * and null character in a text. Other data errors, such as a division by zero, are bugs of the
     * application.
     */
    private static final Set<String> INVALID_DATA_SQL_STATES = Set.of("22001", "22008", "22021");

    private final ErrorResponseFactory errorResponseFactory;

    /**
     * Handles the application's own exceptions.
     */
    @ExceptionHandler(MPException.class)
    public ResponseEntity<ErrorResponse> handleMPException(MPException ex, HttpServletRequest request) {
        log.warn("MP error on {} {}: {}", request.getMethod(), request.getRequestURI(), ex.getMessageKey());
        return build(ex.getStatus(), ex.getMessageKey(), request, Map.of(), ex.getMessageArgs());
    }

    /**
     * Handles validation errors in the request body, including one message per invalid field.
     * Class-level errors use the object name as key.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> details = new LinkedHashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> addDetail(details, error));
        return buildValidationError(request, details);
    }

    /**
     * Handles validation errors in controller parameters, including one message per invalid parameter.
     * An invalid return value is a server error.
     */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleParameterValidation(
            HandlerMethodValidationException ex, HttpServletRequest request) {
        if (ex.isForReturnValue()) {
            return buildUnexpectedError(ex, request);
        }

        Map<String, String> details = new LinkedHashMap<>();
        for (ParameterValidationResult result : ex.getParameterValidationResults()) {
            if (result instanceof ParameterErrors objectErrors) {
                objectErrors.getAllErrors().forEach(error -> addDetail(details, error));
            } else {
                String name = result.getMethodParameter().getParameterName();
                String key = name != null ? name : "arg" + result.getMethodParameter().getParameterIndex();
                result.getResolvableErrors().forEach(error -> details.putIfAbsent(key, error.getDefaultMessage()));
            }
        }
        for (MessageSourceResolvable error : ex.getCrossParameterValidationResults()) {
            details.putIfAbsent("request", error.getDefaultMessage());
        }
        return buildValidationError(request, details);
    }

    /**
     * Handles malformed request bodies and URL parameters, parameters of the wrong type and sorting by an
     * unknown field.
     */
    @ExceptionHandler({ HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            PropertyReferenceException.class, InvalidParameterException.class })
    public ResponseEntity<ErrorResponse> handleBadRequest(Exception ex, HttpServletRequest request) {
        // The exception message is not logged because it may contain values sent by the user
        log.warn("Bad request on {} {}: {}", request.getMethod(), request.getRequestURI(),
                ex.getClass().getSimpleName());
        return build(HttpStatus.BAD_REQUEST, "error.request.invalid", request, Map.of());
    }

    /**
     * Handles failed logins, including locked, disabled and expired accounts. All cases share the same
     * message to avoid revealing which accounts exist.
     */
    @ExceptionHandler({ BadCredentialsException.class, AccountStatusException.class })
    public ResponseEntity<ErrorResponse> handleAuthentication(Exception ex, HttpServletRequest request) {
        log.warn("Authentication error on {} {}: {}", request.getMethod(), request.getRequestURI(), ex.getMessage());
        return build(HttpStatus.UNAUTHORIZED, "error.authorization.badCredentials", request, Map.of());
    }

    /**
     * Handles requests from users without permission to perform the action.
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(
            AccessDeniedException ex, HttpServletRequest request) {
        log.warn("Authorization error on {} {}: {}", request.getMethod(), request.getRequestURI(), ex.getMessage());
        return build(HttpStatus.FORBIDDEN, "error.authorization.denied", request, Map.of());
    }

    /**
     * Handles data rejected by the database. Duplicates and broken references are returned as 409, and
     * values that it does not support as 400; any other violation is a server error, since the request
     * should have been validated earlier.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrity(
            DataIntegrityViolationException ex, HttpServletRequest request) {
        String sqlState = findSqlState(ex);
        if (sqlState != null && CONFLICT_SQL_STATES.contains(sqlState)) {
            // The exception message is not logged because it contains the conflicting values
            log.warn("Data conflict on {} {}: SQL state {}", request.getMethod(), request.getRequestURI(), sqlState);
            return build(HttpStatus.CONFLICT, "error.data.conflict", request, Map.of());
        }
        if (sqlState != null && INVALID_DATA_SQL_STATES.contains(sqlState)) {
            log.warn("Invalid data on {} {}: SQL state {}", request.getMethod(), request.getRequestURI(), sqlState);
            return build(HttpStatus.BAD_REQUEST, "error.request.invalid", request, Map.of());
        }

        return buildUnexpectedError(ex, request);
    }

    /**
     * Handles any other exception. Spring MVC client errors (404, 405, 415...) keep their own
     * status and headers; everything else is returned as 500 without exposing internal details.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneralException(Exception ex, HttpServletRequest request) {
        if (ex instanceof org.springframework.web.ErrorResponse springError
                && springError.getStatusCode().is4xxClientError()) {
            log.warn("Request error on {} {}: {}", request.getMethod(), request.getRequestURI(), ex.getMessage());
            HttpStatus resolved = HttpStatus.resolve(springError.getStatusCode().value());
            HttpStatus status = resolved != null ? resolved : HttpStatus.BAD_REQUEST;
            return build(status, springError.getHeaders(), requestErrorKey(status), request, Map.of());
        }

        return buildUnexpectedError(ex, request);
    }

    /**
     * Returns the message key that describes a request rejected by Spring MVC.
     */
    private String requestErrorKey(HttpStatus status) {
        return switch (status) {
            case NOT_FOUND -> "error.request.notFound";
            case METHOD_NOT_ALLOWED -> "error.request.methodNotAllowed";
            case UNSUPPORTED_MEDIA_TYPE -> "error.request.unsupportedMediaType";
            default -> "error.request.invalid";
        };
    }

    /**
     * Adds a validation error, keeping only the first message of each field or object.
     */
    private void addDetail(Map<String, String> details, ObjectError error) {
        String key = error instanceof FieldError fieldError ? fieldError.getField() : error.getObjectName();
        details.putIfAbsent(key, error.getDefaultMessage());
    }

    private ResponseEntity<ErrorResponse> buildValidationError(
            HttpServletRequest request, Map<String, String> details) {
        log.warn("Validation error on {} {}: {}", request.getMethod(), request.getRequestURI(), details);
        return build(HttpStatus.BAD_REQUEST, "validation.request.invalid", request, details);
    }

    private ResponseEntity<ErrorResponse> buildUnexpectedError(Exception ex, HttpServletRequest request) {
        log.error("Unexpected error on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "error.internal", request, Map.of());
    }

    /**
     * Returns the SQL state of the database error that caused the exception, or {@code null} if there is none.
     */
    private String findSqlState(Throwable ex) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sqlException) {
                return sqlException.getSQLState();
            }
        }
        return null;
    }

    /**
     * Builds the error response with the message translated from the given key.
     */
    private ResponseEntity<ErrorResponse> build(HttpStatus status, String messageKey,
            HttpServletRequest request, Map<String, String> details, Object... args) {
        return build(status, HttpHeaders.EMPTY, messageKey, request, details, args);
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, HttpHeaders headers, String messageKey,
            HttpServletRequest request, Map<String, String> details, Object... args) {
        return ResponseEntity.status(status)
                .headers(headers)
                .body(errorResponseFactory.create(status, messageKey, request, details, args));
    }
}
