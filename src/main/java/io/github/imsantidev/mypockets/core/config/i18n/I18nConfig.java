package io.github.imsantidev.mypockets.core.config.i18n;

import java.util.Locale;

import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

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
     * Sets the default locale to Spanish ("es").
     * @return
     */
    @Bean
    public LocaleResolver localeResolver() {
        AcceptHeaderLocaleResolver resolver =
                new AcceptHeaderLocaleResolver();

        resolver.setDefaultLocale(Locale.forLanguageTag("es"));

        return resolver;
    }
}
