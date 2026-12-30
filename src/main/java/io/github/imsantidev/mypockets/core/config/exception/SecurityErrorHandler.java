package io.github.imsantidev.mypockets.core.config.exception;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.LocaleResolver;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.json.JsonMapper;

/**
 * Writes an {@link ErrorResponse} for requests rejected by the security filters, which never reach
 * {@link GlobalExceptionHandler}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SecurityErrorHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ErrorResponseFactory errorResponseFactory;
    private final LocaleResolver localeResolver;
    private final JsonMapper jsonMapper;

    /**
     * Handles requests to a protected endpoint without valid authentication.
     */
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException ex) throws IOException {
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        write(request, response, HttpStatus.UNAUTHORIZED, "error.authentication.required");
    }

    /**
     * Handles requests from authenticated users without permission to access the endpoint, with a
     * specific message for those who must change their password first.
     */
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
            AccessDeniedException ex) throws IOException {
        String messageKey = ex instanceof PasswordChangeRequiredException
                ? "error.authorization.passwordChangeRequired"
                : "error.authorization.denied";
        write(request, response, HttpStatus.FORBIDDEN, messageKey);
    }

    private void write(HttpServletRequest request, HttpServletResponse response,
            HttpStatus status, String messageKey) throws IOException {
        log.warn("Security error on {} {}: {}", request.getMethod(), request.getRequestURI(), status);
        if (response.isCommitted()) {
            return;
        }

        ErrorResponse body = errorResponseFactory.create(
                localeResolver.resolveLocale(request), status, messageKey, request, Map.of());
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(jsonMapper.writeValueAsString(body));
    }
}
