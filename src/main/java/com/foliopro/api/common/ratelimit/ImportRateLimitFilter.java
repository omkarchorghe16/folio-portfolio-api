package com.foliopro.api.common.ratelimit;

import com.foliopro.api.common.config.RequestPaths;
import tools.jackson.databind.ObjectMapper;
import com.foliopro.api.auth.AuthenticatedUser;
import com.foliopro.api.auth.CurrentUser;
import com.foliopro.api.common.exception.Problems;
import io.github.bucket4j.ConsumptionProbe;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;

/**
 * Limits the CSV imports (watchlists and the ETF catalog), which each read and parse up to 5 MB: per person (the account of
 * a valid access token) and per client address. Answers 429 with {@code Retry-After} and the standard problem body past a
 * limit. Runs right after {@link com.foliopro.api.auth.UserScopeFilter}, which has by then put the person on the request;
 * a call without a person is limited by address only. Everything else is not limited.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class ImportRateLimitFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(ImportRateLimitFilter.class);
    private final RateLimitProperties properties;
    private final ObjectMapper objectMapper;
    private final MeterRegistry meters;
    private final RateBuckets buckets = new RateBuckets();

    public ImportRateLimitFilter(RateLimitProperties properties, ObjectMapper objectMapper, MeterRegistry meters) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.meters = meters;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !properties.enabled() || !"POST".equals(request.getMethod())
                || !isImport(RequestPaths.of(request));
    }

    /**
     * The import endpoints /api/v1/watchlists/import and /api/v1/etf-catalog/{market}/import, with or without the
     * /users/{id} prefix that the web app may add. Compared segment by segment, not with a pattern.
     */
    static boolean isImport(String path) {
        String[] segments = (path.endsWith("/") ? path.substring(0, path.length() - 1) : path).split("/", -1);
        // segments[0] is empty (the path starts with /)
        int next = 3;
        if (segments.length < 5 || !segments[1].equals("api") || !segments[2].equals("v1")) {
            return false;
        }
        if (segments[next].equals("users")) {
            next += 2;
        }
        int remaining = segments.length - next;
        if (remaining == 2) {
            return segments[next].equals("watchlists") && segments[next + 1].equals("import");
        }
        return remaining == 3 && segments[next].equals("etf-catalog") && !segments[next + 1].isEmpty()
                && segments[next + 2].equals("import");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Optional<AuthenticatedUser> user = CurrentUser.of(request);
        if (user.isPresent() && !allowed("user", "import:user:" + user.get().accountId(),
                properties.importPerUserPerMinute(), request, response)) {
            return;
        }
        if (!allowed("address", "import:address:" + ClientAddress.of(request), properties.importPerAddressPerMinute(),
                request, response)) {
            return;
        }
        chain.doFilter(request, response);
    }

    /** False after answering 429. */
    private boolean allowed(String scope, String key, int perMinute, HttpServletRequest request,
                            HttpServletResponse response) throws IOException {
        if (perMinute <= 0) {
            return true;
        }
        ConsumptionProbe probe = buckets.tryConsume(key, perMinute);
        meters.counter("ratelimit.requests", "group", "import", "scope", scope,
                "result", probe.isConsumed() ? "allowed" : "rejected").increment();
        if (probe.isConsumed()) {
            return true;
        }
        long seconds = Math.max(1, Duration.ofNanos(probe.getNanosToWaitForRefill()).plusMillis(999).toSeconds());
        // The address and the account are not logged; the metric already counts the rejection.
        log.warn("Refused an import over the {} limit: perMinute={} retryAfterSeconds={}", scope, perMinute, seconds);
        ProblemDetail problem = Problems.of(HttpStatus.TOO_MANY_REQUESTS,
                "Too many imports. Try again in " + seconds + (seconds == 1 ? " second." : " seconds."), Map.of());
        problem.setInstance(URI.create(request.getRequestURI()));
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setHeader(HttpHeaders.RETRY_AFTER, Long.toString(seconds));
        objectMapper.writeValue(response.getOutputStream(), problem);
        return false;
    }
}
