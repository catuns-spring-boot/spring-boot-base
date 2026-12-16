package xyz.catuns.spring.base.exception.handler;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import xyz.catuns.spring.base.exception.controller.ControllerException;
import xyz.catuns.spring.base.properties.ExceptionHandlerMetadata;

import java.net.URI;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Application-wide fallback handler that answers with RFC 7807 problem details.
 * <p>
 * Ordered last, so more specific advice (such as the data integrity handler, or the
 * application's own advice) gets the first chance at an exception.
 */
@Order(Ordered.LOWEST_PRECEDENCE)
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    static final String INTERNAL_ERROR_DETAIL = "An unexpected error occurred";

    /**
     * Spring Security turns these into 401/403 in its filter chain; answering them here as 500
     * would bypass it. Matched by name so Spring Security stays optional.
     */
    private static final Set<String> SECURITY_EXCEPTIONS = Set.of(
            "org.springframework.security.access.AccessDeniedException",
            "org.springframework.security.core.AuthenticationException");

    private final ExceptionHandlerMetadata properties;

    public GlobalExceptionHandler(ExceptionHandlerMetadata properties) {
        this.properties = properties;
    }

    /** Spring MVC's own mapping of its standard exceptions (404, 405, 415, unreadable body, ...). */
    private final ResponseEntityExceptionHandler standardExceptions = new ResponseEntityExceptionHandler() {
    };

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> genericExceptionHandler(
            Exception e,
            HttpServletRequest request
    ) throws Exception {
        if (isSecurityException(e)) {
            throw e;
        }

        ResponseEntity<ProblemDetail> standard = handleStandardException(e, request);
        if (standard != null) {
            return standard;
        }

        if (properties.isLogExceptions()) {
            log.error("[{}] {} [path {}]", e.getClass().getSimpleName(), e.getMessage(), request.getRequestURI(), e);
        }

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                properties.isIncludeMessage() ? e.getMessage() : INTERNAL_ERROR_DETAIL
        );

        problemDetail.setInstance(URI.create(request.getRequestURI()));
        problemDetail.setProperty("timestamp", Instant.now());
        problemDetail.setTitle(e.getClass().getSimpleName());

        if (properties.isIncludeStackTrace()) {
            problemDetail.setProperty("stackTrace",
                    Arrays.stream(e.getStackTrace())
                            .limit(10)
                            .map(StackTraceElement::toString)
                            .collect(Collectors.toList())
            );
        }

        if (properties.isIncludeCause() && e.getCause() != null) {
            problemDetail.setProperty("cause", e.getCause().getMessage());
        }

        return ResponseEntity
                .status(problemDetail.getStatus())
                .body(problemDetail);
    }

    @ExceptionHandler(ControllerException.class)
    public ResponseEntity<ProblemDetail> controllerExceptionHandler(
            ControllerException e,
            HttpServletRequest request
    ) {
        if (properties.isLogExceptions()) {
            log.warn("Controller exception at {}: {}", request.getRequestURI(), e.getMessage());
        }

        e.setInstance(URI.create(request.getRequestURI()));
        return ResponseEntity
                .status(e.getStatusCode())
                .headers(e.getHeaders())
                .body(e.getBody());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ProblemDetail handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpServletRequest request
    ) {

        if (properties.isLogExceptions()) {
            log.warn("Validation failed at {}", request.getRequestURI());
        }

        ProblemDetail problemDetail = ex.getBody();
        problemDetail.setInstance(URI.create(request.getRequestURI()));

        if (properties.isIncludeBindingErrors()) {
            Map<String, String> errors = new HashMap<>();
            ex.getBindingResult().getFieldErrors().forEach(error ->
                    errors.put(error.getField(), error.getDefaultMessage())
            );
            problemDetail.setProperty("errors", errors);
        }

        return problemDetail;
    }

    /**
     * Answers Spring MVC's standard exceptions (including any {@link org.springframework.web.ErrorResponse}
     * such as {@link org.springframework.web.server.ResponseStatusException}) with their own status,
     * or returns {@code null} for anything else.
     */
    private ResponseEntity<ProblemDetail> handleStandardException(Exception e, HttpServletRequest request) {
        ResponseEntity<Object> response;
        try {
            response = standardExceptions.handleException(e, new ServletWebRequest(request));
        } catch (Exception notStandard) {
            return null;
        }
        if (response == null || !(response.getBody() instanceof ProblemDetail body)) {
            return null;
        }

        if (properties.isLogExceptions()) {
            log.warn("[{}] {} [path {}]", e.getClass().getSimpleName(), e.getMessage(), request.getRequestURI());
        }

        body.setInstance(URI.create(request.getRequestURI()));
        return ResponseEntity
                .status(response.getStatusCode())
                .headers(response.getHeaders())
                .body(body);
    }

    private static boolean isSecurityException(Throwable e) {
        for (Class<?> type = e.getClass(); type != null; type = type.getSuperclass()) {
            if (SECURITY_EXCEPTIONS.contains(type.getName())) {
                return true;
            }
        }
        return false;
    }
}
