package io.github.imsantidev.mypockets.core.config.i18n;

import java.util.List;
import java.util.Locale;

import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.http.HttpHeaders;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import jakarta.servlet.http.HttpServletRequest;

@Configuration
public class I18nConfig {

    /**
     * Configures the message source for internationalization.
     * Loads messages from the "messages" resource bundle and sets the default encoding to UTF-8.
     * Unsupported locales use the base bundle (Spanish) instead of the server's system locale.
     * @return
     */
    @Bean
    public MessageSource messageSource() {
        ReloadableResourceBundleMessageSource ms =
                new ReloadableResourceBundleMessageSource();
        ms.setBasename("classpath:messages/messages");
        ms.setDefaultEncoding("UTF-8");
        ms.setFallbackToSystemLocale(false);
        return ms;
    }

    /**
     * Configures the locale resolver to determine the user's locale based on the "Accept-Language" header.
     * Only the languages with a message file are supported. Any other one uses Spanish, also in the
     * validation messages, which come from a library that has many more languages. The value "*", which some
     * HTTP clients send by default, would otherwise use the language of the server.
     * @return
     */
    @Bean
    public LocaleResolver localeResolver() {
        AcceptHeaderLocaleResolver resolver =
                new AcceptHeaderLocaleResolver() {
                    @Override
                    public Locale resolveLocale(HttpServletRequest request) {
                        String header = request.getHeader(HttpHeaders.ACCEPT_LANGUAGE);
                        return header != null && header.strip().startsWith("*")
                                ? getDefaultLocale()
                                : super.resolveLocale(request);
                    }
                };

        Locale spanish = Locale.forLanguageTag("es");
        resolver.setDefaultLocale(spanish);
        resolver.setSupportedLocales(List.of(spanish, Locale.ENGLISH));

        return resolver;
    }
}
