package io.github.imsantidev.mypockets.core.config.exception;

import java.time.Instant;
import java.util.Locale;
import java.util.Map;

import org.springframework.context.NoSuchMessageException;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import io.github.imsantidev.mypockets.core.config.i18n.I18nService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Builds every {@link ErrorResponse}, so controllers and security filters share the same format.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ErrorResponseFactory {

    private static final String FALLBACK_KEY = "error.internal";

    private final I18nService i18nService;

    /**
     * Creates an error response translated to the locale of the current request.
     */
    public ErrorResponse create(HttpStatus status, String messageKey, HttpServletRequest request,
            Map<String, String> details, Object... args) {
        return create(LocaleContextHolder.getLocale(), status, messageKey, request, details, args);
    }

    /**
     * Creates an error response translated to the given locale. Intended for code that runs before
     * Spring MVC resolves the request locale, such as security filters.
     */
    public ErrorResponse create(Locale locale, HttpStatus status, String messageKey, HttpServletRequest request,
            Map<String, String> details, Object... args) {
        return ErrorResponse.builder()
                .message(resolveMessage(locale, status, messageKey, args))
                .status(status.value())
                .error(status.getReasonPhrase())
                .timestamp(Instant.now())
                .path(request.getRequestURI())
                .details(details)
                .build();
    }

    /**
     * Resolves the message without ever failing, since an exception here would hide the original error.
     */
    private String resolveMessage(Locale locale, HttpStatus status, String messageKey, Object... args) {
        try {
            return i18nService.get(locale, messageKey, args);
        } catch (NoSuchMessageException ex) {
            log.error("Missing message key: {}", messageKey);
        }

        try {
            return i18nService.get(locale, FALLBACK_KEY);
        } catch (NoSuchMessageException ex) {
            return status.getReasonPhrase();
        }
    }
}
