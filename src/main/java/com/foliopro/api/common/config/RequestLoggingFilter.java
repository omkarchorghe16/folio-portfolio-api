package com.foliopro.api.common.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Gives each request an ID (returned in the X-Request-ID header and added to every log line of the request)
 * and logs one line with method, path, status and duration: INFO, WARN for 4xx, ERROR for 5xx. The stack
 * trace is logged by ApiExceptionHandler. Query strings, headers and bodies are never logged.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLoggingFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);
    private static final String REQUEST_ID_KEY = "requestId";
    private static final String REQUEST_ID_HEADER = "X-Request-ID";
    private static final Pattern SAFE_REQUEST_ID = Pattern.compile("[A-Za-z0-9._-]{1,64}");

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // Kubernetes probes these every few seconds.
        return request.getRequestURI().startsWith("/actuator");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String requestId = requestId(request);
        MDC.put(REQUEST_ID_KEY, requestId);
        response.setHeader(REQUEST_ID_HEADER, requestId);
        long startNanos = System.nanoTime();
        boolean completed = false;
        try {
            filterChain.doFilter(request, response);
            completed = true;
        } finally {
            int status = completed ? response.getStatus() : HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
            logResult(request, status, (System.nanoTime() - startNanos) / 1_000_000);
            MDC.remove(REQUEST_ID_KEY);
        }
    }

    private String requestId(HttpServletRequest request) {
        String received = request.getHeader(REQUEST_ID_HEADER);
        if (received != null && SAFE_REQUEST_ID.matcher(received).matches()) {
            return received;
        }
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    private void logResult(HttpServletRequest request, int status, long elapsedMillis) {
        String method = request.getMethod();
        String path = request.getRequestURI().replaceAll("[\\r\\n\\p{Cntrl}]", "?");
        if (status >= 500) {
            log.error("Request failed: {} {} status={} durationMs={}", method, path, status, elapsedMillis);
        } else if (status >= 400) {
            log.warn("Request rejected: {} {} status={} durationMs={}", method, path, status, elapsedMillis);
        } else {
            log.info("Request completed: {} {} status={} durationMs={}", method, path, status, elapsedMillis);
        }
    }
}
