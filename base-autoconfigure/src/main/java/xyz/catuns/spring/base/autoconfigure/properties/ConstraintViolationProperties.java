package xyz.catuns.spring.base.autoconfigure.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import xyz.catuns.spring.base.constraint.properties.ConstraintViolationMetadata;

@ConfigurationProperties(prefix = "app.exception.constraint")
public class ConstraintViolationProperties extends ConstraintViolationMetadata {
    /**
     * Enable or disable the constraint violation handler.
     * <p>
     * When disabled, no constraint violation beans will be registered and
     * exceptions will fall back to default Spring Boot error handling.
     * <p>
     * Default: {@code true}
     */
    private boolean enabled = true;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
