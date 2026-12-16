package xyz.catuns.spring.base.autoconfigure.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import xyz.catuns.spring.base.constraint.handler.ConstraintViolationSettings;

/**
 * Database constraint violation handling.
 *
 * @param enabled               Register the constraint violation handler and parsers.
 * @param includeRejectedValues Add the rejected value to the response. It can be sensitive.
 * @param statusCode            HTTP status of the response: 409 (Conflict), 400 (Bad Request) or
 *                              422 (Unprocessable Content) are typical. Must be a 4xx or 5xx code.
 */
@ConfigurationProperties(prefix = ConstraintViolationProperties.PREFIX)
public record ConstraintViolationProperties(
        @DefaultValue("true") boolean enabled,
        boolean includeRejectedValues,
        @DefaultValue("409") int statusCode
) implements ConstraintViolationSettings {

    public static final String PREFIX = "base.exception.constraint";

    public ConstraintViolationProperties {
        if (statusCode < 400 || statusCode > 599) {
            throw new IllegalArgumentException(
                    PREFIX + ".status-code must be a 4xx or 5xx code, but was " + statusCode);
        }
    }
}
