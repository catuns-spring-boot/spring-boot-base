package xyz.catuns.spring.base.autoconfigure.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import xyz.catuns.spring.base.properties.ExceptionHandlerMetadata;

/**
 * Global exception handler settings under {@code app.exception}.
 */
@Getter
@Setter
@ConfigurationProperties(prefix = ExceptionHandlerProperties.PREFIX)
public class ExceptionHandlerProperties extends ExceptionHandlerMetadata {

    public static final String PREFIX = "app.exception";

    /**
     * Enable or disable global exception handler
     *
     */
    private boolean enabled = true;

}
