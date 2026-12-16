package xyz.catuns.spring.base.exception.handler;

/**
 * What {@link GlobalExceptionHandler} puts in its responses and logs.
 * <p>
 * Bound from {@code base.exception.*} by the auto-configuration; implement it directly to create
 * the handler yourself.
 */
public interface ExceptionHandlerSettings {

    /** Add the first stack frames to 500 responses (development only). */
    boolean includeStackTrace();

    /** Use the exception message as the detail of 500 responses (development only). */
    boolean includeMessage();

    /** Add the cause's message to 500 responses (development only). */
    boolean includeCause();

    /** Add field errors to validation (400) responses. */
    boolean includeBindingErrors();

    /** Log handled exceptions. */
    boolean logExceptions();
}
