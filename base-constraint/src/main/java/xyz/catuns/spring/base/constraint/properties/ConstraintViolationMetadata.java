package xyz.catuns.spring.base.constraint.properties;

/**
 * Configuration properties for constraint violation handling.
 * <p>
 * This allows customization of how database constraint violations are processed
 * and returned to clients as RFC 7807 Problem Details.
 *
 * @author Devin Catuns
 * @since 1.0.0
 */
public class ConstraintViolationMetadata {

    /**
     * Include rejected values in the response.
     * <p>
     * When enabled, the actual value that caused the constraint violation will
     * be included in the problem detail. Be cautious with sensitive data.
     * <p>
     * Default: {@code false}
     */
    private boolean includeRejectedValues = false;

    /**
     * HTTP status code to use for constraint violations.
     * <p>
     * Common values:
     * <ul>
     *   <li>400 (Bad Request) - Generic client error</li>
     *   <li>409 (Conflict) - Recommended for constraint violations</li>
     *   <li>422 (Unprocessable Entity) - Semantic errors</li>
     * </ul>
     * <p>
     * Default: {@code 409}
     */
    private int statusCode = 409;

    public boolean isIncludeRejectedValues() {
        return includeRejectedValues;
    }

    public void setIncludeRejectedValues(boolean includeRejectedValues) {
        this.includeRejectedValues = includeRejectedValues;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public void setStatusCode(int statusCode) {
        this.statusCode = statusCode;
    }
}
