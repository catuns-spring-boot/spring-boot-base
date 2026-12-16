package xyz.catuns.spring.base.autoconfigure.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import xyz.catuns.spring.base.exception.handler.ExceptionHandlerSettings;

/**
 * Global exception handler settings.
 *
 * @param enabled              Register the global exception handler.
 * @param includeStackTrace    Add the first stack frames to 500 responses (development only).
 * @param includeMessage       Use the exception message as the detail of 500 responses (development
 *                             only); messages can carry SQL, credentials or other internals.
 * @param includeCause         Add the cause's message to 500 responses (development only).
 * @param includeBindingErrors Add field errors to validation (400) responses.
 * @param logExceptions        Log handled exceptions.
 */
@ConfigurationProperties(prefix = ExceptionHandlerProperties.PREFIX)
public record ExceptionHandlerProperties(
        @DefaultValue("true") boolean enabled,
        boolean includeStackTrace,
        boolean includeMessage,
        boolean includeCause,
        @DefaultValue("true") boolean includeBindingErrors,
        @DefaultValue("true") boolean logExceptions
) implements ExceptionHandlerSettings {

    public static final String PREFIX = "base.exception";
}
