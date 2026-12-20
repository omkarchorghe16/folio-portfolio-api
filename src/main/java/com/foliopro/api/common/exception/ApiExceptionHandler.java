package com.foliopro.api.common.exception;

import com.foliopro.api.auth.ForbiddenException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;

/** Shapes every error as an RFC 9457 problem (see {@link Problems}). */
@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(ForbiddenException.class)
    ResponseEntity<ProblemDetail> forbidden(ForbiddenException exception, HttpServletRequest request) {
        logClientFailure(HttpStatus.FORBIDDEN.value(), "forbidden", request);
        return response(HttpStatus.FORBIDDEN, exception.getMessage(), Map.of());
    }

    @ExceptionHandler(NoSuchElementException.class)
    ResponseEntity<ProblemDetail> notFound(NoSuchElementException exception, HttpServletRequest request) {
        logClientFailure(HttpStatus.NOT_FOUND.value(), "not found", request);
        return response(HttpStatus.NOT_FOUND, exception.getMessage(), Map.of());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ProblemDetail> badRequest(IllegalArgumentException exception, HttpServletRequest request) {
        logClientFailure(HttpStatus.BAD_REQUEST.value(), "invalid argument", request);
        return response(HttpStatus.BAD_REQUEST, exception.getMessage(), Map.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ProblemDetail> validation(MethodArgumentNotValidException exception, HttpServletRequest request) {
        Map<String, String> details = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors()
                .forEach(error -> details.put(error.getField(), error.getDefaultMessage()));
        logValidationFailure(details, request);
        return response(HttpStatus.BAD_REQUEST, "Request validation failed", details);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ProblemDetail> constraintViolation(ConstraintViolationException exception, HttpServletRequest request) {
        Map<String, String> details = new LinkedHashMap<>();
        exception.getConstraintViolations()
                .forEach(violation -> details.put(violation.getPropertyPath().toString(), violation.getMessage()));
        logValidationFailure(details, request);
        return response(HttpStatus.BAD_REQUEST, "Request validation failed", details);
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class,
            org.springframework.http.converter.HttpMessageNotReadableException.class})
    ResponseEntity<ProblemDetail> malformed(Exception exception, HttpServletRequest request) {
        logClientFailure(HttpStatus.BAD_REQUEST.value(), "malformed request", request);
        return response(HttpStatus.BAD_REQUEST, "Invalid request parameter or JSON body", Map.of());
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ProblemDetail> statusException(ResponseStatusException exception, HttpServletRequest request) {
        if (exception.getStatusCode().is5xxServerError()) {
            log.error("API request failed: status={} method={} path={}", exception.getStatusCode().value(),
                    request.getMethod(), sanitize(request.getRequestURI()), exception);
        } else {
            logClientFailure(exception.getStatusCode().value(), "request rejected", request);
        }
        String reason = exception.getReason() != null ? exception.getReason() : exception.getBody().getDetail();
        return ResponseEntity.status(exception.getStatusCode()).headers(exception.getHeaders())
                .body(Problems.of(exception.getStatusCode(), reason, Map.of()));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ProblemDetail> unknownPath(NoResourceFoundException exception, HttpServletRequest request) {
        logClientFailure(HttpStatus.NOT_FOUND.value(), "unknown path", request);
        return response(HttpStatus.NOT_FOUND, "No such endpoint", Map.of());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ProblemDetail> wrongMethod(HttpRequestMethodNotSupportedException exception,
                                         HttpServletRequest request) {
        logClientFailure(HttpStatus.METHOD_NOT_ALLOWED.value(), "method not allowed", request);
        return response(HttpStatus.METHOD_NOT_ALLOWED, "Method not allowed for this endpoint", Map.of());
    }

    /**
     * Spring's own request errors (an unsupported media type, a missing parameter, ...) keep the status and headers they
     * carry; anything else is a server error whose cause is only logged.
     */
    @ExceptionHandler(Exception.class)
    ResponseEntity<ProblemDetail> unexpected(Exception exception, HttpServletRequest request) {
        if (exception instanceof ErrorResponse framework) {
            logClientFailure(framework.getStatusCode().value(), "request rejected", request);
            return ResponseEntity.status(framework.getStatusCode()).headers(framework.getHeaders())
                    .body(Problems.of(framework.getStatusCode(), framework.getBody().getDetail(), Map.of()));
        }
        log.error("Unhandled API exception: method={} path={}", request.getMethod(),
                sanitize(request.getRequestURI()), exception);
        return response(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected server error", Map.of());
    }

    private void logClientFailure(int status, String category, HttpServletRequest request) {
        log.warn("API request failed: status={} category={} method={} path={}", status, category,
                request.getMethod(), sanitize(request.getRequestURI()));
    }

    private void logValidationFailure(Map<String, String> details, HttpServletRequest request) {
        // Field names only: the messages and rejected values can repeat what the user sent.
        log.warn("API request failed: status=400 category=validation method={} path={} fields={}",
                request.getMethod(), sanitize(request.getRequestURI()), sanitize(String.join(",", details.keySet())));
    }

    private String sanitize(String value) {
        return value.replaceAll("[\\r\\n\\p{Cntrl}]", "?");
    }

    private ResponseEntity<ProblemDetail> response(HttpStatus status, String message, Map<String, String> details) {
        return ResponseEntity.status(status).body(Problems.of(status, message, details));
    }
}
