package xyz.catuns.spring.base.properties;

/**
 * Configuration properties for global exception handling.
 * <p>
 *
 * @author Devin Catuns
 * @since 1.0.0
 */
public class ExceptionHandlerMetadata {

    /**
     * Include stack trace in error responses (dev only)
     */
    private boolean includeStackTrace = false;

    /**
     * Include the exception message as the detail of 500 responses (dev only). Off by
     * default because messages can carry internal details such as SQL or credentials.
     */
    private boolean includeMessage = false;

    /**
     * Include exception cause in error responses
     */
    private boolean includeCause = false;

    /**
     * Include binding errors details
     */
    private boolean includeBindingErrors = true;

    /**
     * Log all exceptions
     */
    private boolean logExceptions = true;

    public boolean isIncludeStackTrace() {
        return includeStackTrace;
    }

    public void setIncludeStackTrace(boolean includeStackTrace) {
        this.includeStackTrace = includeStackTrace;
    }

    public boolean isIncludeMessage() {
        return includeMessage;
    }

    public void setIncludeMessage(boolean includeMessage) {
        this.includeMessage = includeMessage;
    }

    public boolean isIncludeCause() {
        return includeCause;
    }

    public void setIncludeCause(boolean includeCause) {
        this.includeCause = includeCause;
    }

    public boolean isIncludeBindingErrors() {
        return includeBindingErrors;
    }

    public void setIncludeBindingErrors(boolean includeBindingErrors) {
        this.includeBindingErrors = includeBindingErrors;
    }

    public boolean isLogExceptions() {
        return logExceptions;
    }

    public void setLogExceptions(boolean logExceptions) {
        this.logExceptions = logExceptions;
    }
}
