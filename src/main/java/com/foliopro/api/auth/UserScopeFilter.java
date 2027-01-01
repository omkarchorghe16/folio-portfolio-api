package com.foliopro.api.auth;

import com.foliopro.api.common.config.RequestPaths;
import tools.jackson.databind.ObjectMapper;
import com.foliopro.api.common.exception.Problems;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.URI;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Makes every /api call answer only for the person in its access token. A call with a token is checked (401 when it is not
 * valid); the user ID in its path or query must be the person's own, unless they are an admin (403), and a call that names
 * no user ID gets the person's own. A call without a token is answered as before while {@code app.auth.allow-anonymous}
 * is true (counted in the metric {@code portfolio.auth.requests}), and refused with 401 once it is false.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class UserScopeFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(UserScopeFilter.class);
    private static final String BEARER = "Bearer ";
    private static final Pattern USER_IN_PATH = Pattern.compile("^/api/v1/users/([^/]+)(/.*)?$");

    private final AccessTokenVerifier verifier;
    private final AuthProperties properties;
    private final ObjectMapper objectMapper;
    private final MeterRegistry meters;

    public UserScopeFilter(AccessTokenVerifier verifier, AuthProperties properties, ObjectMapper objectMapper,
                           MeterRegistry meters) {
        this.verifier = verifier;
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.meters = meters;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // Probes, the API docs and the browser's CORS preflight carry no token.
        return !RequestPaths.of(request).startsWith("/api/") || "OPTIONS".equals(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith(BEARER)) {
            if (!properties.allowAnonymous()) {
                reject(request, response, HttpStatus.UNAUTHORIZED, "Sign in is required");
                return;
            }
            count("anonymous");
            chain.doFilter(request, response);
            return;
        }
        AuthenticatedUser user;
        try {
            user = verifier.verify(header.substring(BEARER.length()).trim());
        } catch (InvalidTokenException exception) {
            reject(request, response, HttpStatus.UNAUTHORIZED, "Sign in again");
            return;
        }
        if (!user.isAdmin() && namesAnotherUser(request, user.accountId())) {
            reject(request, response, HttpStatus.FORBIDDEN, "This belongs to another user");
            return;
        }
        count(user.isAdmin() ? "admin" : "user");
        request.setAttribute(CurrentUser.REQUEST_ATTRIBUTE, user);
        chain.doFilter(new DefaultUserRequest(request, user.accountId()), response);
    }

    private static boolean namesAnotherUser(HttpServletRequest request, long accountId) {
        String own = Long.toString(accountId);
        Matcher inPath = USER_IN_PATH.matcher(RequestPaths.of(request));
        if (inPath.matches() && !own.equals(inPath.group(1))) {
            return true;
        }
        String[] inQuery = request.getParameterValues(DefaultUserRequest.PARAMETER);
        if (inQuery != null) {
            for (String value : inQuery) {
                if (!own.equals(value)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void count(String result) {
        meters.counter("portfolio.auth.requests", "result", result).increment();
    }

    private void reject(HttpServletRequest request, HttpServletResponse response, HttpStatus status, String message)
            throws IOException {
        count(status == HttpStatus.UNAUTHORIZED ? "unauthorized" : "forbidden");
        log.warn("Refused a call: {}", status.value());
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        if (status == HttpStatus.UNAUTHORIZED) {
            response.setHeader("WWW-Authenticate", "Bearer");
        }
        ProblemDetail problem = Problems.of(status, message, Map.of());
        problem.setInstance(URI.create(request.getRequestURI()));
        objectMapper.writeValue(response.getOutputStream(), problem);
    }
}
