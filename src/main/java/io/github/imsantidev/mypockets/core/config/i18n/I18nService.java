package io.github.imsantidev.mypockets.core.config.i18n;

import java.util.Locale;

import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

@Component
public class I18nService {

    private final MessageSource messageSource;

    public I18nService(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    /**
     * Get the message from the message source based on the key and the current locale.
     * Some messages may have placeholders that can be replaced with the provided arguments.
     * Example: If the message in the properties file is "Hello, {0}!", and you call get("greeting", "John"), it will   return "Hello, John!".
     * @param key the key of the message
     * @param args the arguments to be replaced in the message
     * @return the localized message
     */
    public String get(String key, Object... args) {
        return get(LocaleContextHolder.getLocale(), key, args);
    }

    /**
     * Get the message for an explicit locale, for code that runs outside Spring MVC's request handling.
     * @param locale the locale of the message
     * @param key the key of the message
     * @param args the arguments to be replaced in the message
     * @return the localized message
     */
    public String get(Locale locale, String key, Object... args) {
        return messageSource.getMessage(key, args, locale);
    }
}
