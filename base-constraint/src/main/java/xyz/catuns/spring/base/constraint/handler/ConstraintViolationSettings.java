package xyz.catuns.spring.base.constraint.handler;

/**
 * How {@link GlobalDataIntegrityExceptionHandler} answers constraint violations.
 * <p>
 * Bound from {@code base.exception.constraint.*} by the auto-configuration; implement it directly
 * to create the handler yourself.
 */
public interface ConstraintViolationSettings {

    /** Add the rejected value to the response. It can be sensitive, so the default is off. */
    boolean includeRejectedValues();

    /** HTTP status of the response, a 4xx or 5xx code (default 409 Conflict). */
    int statusCode();
}
