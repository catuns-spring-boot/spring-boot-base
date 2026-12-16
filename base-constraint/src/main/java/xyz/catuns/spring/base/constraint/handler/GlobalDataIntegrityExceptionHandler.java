package xyz.catuns.spring.base.constraint.handler;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import xyz.catuns.spring.base.constraint.properties.ConstraintViolationMetadata;
import xyz.catuns.spring.base.constraint.parser.ConstraintViolationInfo;
import xyz.catuns.spring.base.constraint.parser.ConstraintViolationParser;

import java.net.URI;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.Instant;

/**
 * Answers database constraint violations with a user-friendly problem detail.
 * <p>
 * Ordered just ahead of the fallback {@code GlobalExceptionHandler}, whose
 * {@code @ExceptionHandler(Exception.class)} would otherwise take these exceptions whenever it
 * happens to be registered first. Advice that the application orders explicitly still comes first.
 */
@Order(GlobalDataIntegrityExceptionHandler.ORDER)
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalDataIntegrityExceptionHandler {

    public static final int ORDER = Ordered.LOWEST_PRECEDENCE - 100;

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(GlobalDataIntegrityExceptionHandler.class);

    private final ConstraintViolationParser parser;
    private final ConstraintViolationMetadata properties;


    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> handleDataIntegrityViolation(
            DataIntegrityViolationException e,
            HttpServletRequest request
    ) {
        String rootCause = e.getMostSpecificCause().getMessage();

        log.warn("Data integrity violation at {}: {}", request.getRequestURI(), rootCause);
        log.debug("Data integrity violation stack trace", e);

        ConstraintViolationInfo violationInfo = parser.parse(rootCause);

        HttpStatus status = HttpStatus.valueOf(properties.getStatusCode());

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                status,
                violationInfo.getUserFriendlyMessage()
        );

        problemDetail.setTitle("Data Integrity Violation");
        problemDetail.setInstance(URI.create(request.getRequestURI()));
        problemDetail.setProperty("timestamp", Instant.now());
        problemDetail.setProperty("violationType", violationInfo.getType());

        if (violationInfo.getConstraintName() != null) {
            problemDetail.setProperty("constraint", violationInfo.getConstraintName());
        }

        if (violationInfo.getField() != null) {
            problemDetail.setProperty("field", violationInfo.getField());
        }

        // Include rejected values if configured
        if (properties.isIncludeRejectedValues() && violationInfo.getValue() != null) {
            problemDetail.setProperty("rejectedValue", violationInfo.getValue());
        }

        // Expose technical details if configured (for development)
        if (properties.isExposeTechnicalDetails()) {
            problemDetail.setProperty("technicalMessage", rootCause);
        }

        return ResponseEntity
                .status(status)
                .body(problemDetail);
    }

    @ExceptionHandler(SQLIntegrityConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> handleSQLIntegrityViolation(
            SQLIntegrityConstraintViolationException e,
            HttpServletRequest request
    ) {
        // Wrap and delegate to DataIntegrityViolationException handler
        DataIntegrityViolationException wrappedException =
                new DataIntegrityViolationException(e.getMessage(), e);

        return handleDataIntegrityViolation(wrappedException, request);
    }
}
