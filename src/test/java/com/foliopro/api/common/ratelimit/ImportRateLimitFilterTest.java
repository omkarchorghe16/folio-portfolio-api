package com.foliopro.api.common.ratelimit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.ObjectMapper;
import com.foliopro.api.auth.AuthenticatedUser;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.json.ProblemDetailJacksonMixin;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class ImportRateLimitFilterTest {
    private static final String USER_ATTRIBUTE = "com.foliopro.api.auth.CurrentUser";
    // Built as Spring Boot builds its own: with the date module and the ProblemDetail mixin the filter relies on.
    private final ObjectMapper mapper = JsonMapper.builderWithJackson2Defaults()
            .addMixIn(ProblemDetail.class, ProblemDetailJacksonMixin.class).build();
    private SimpleMeterRegistry meters;
    private ImportRateLimitFilter filter;

    @BeforeEach
    void setUp() {
        meters = new SimpleMeterRegistry();
        filter = new ImportRateLimitFilter(new RateLimitProperties(true, 2, 5), mapper, meters);
    }

    private MockHttpServletResponse call(String method, String path, Long account, String forwardedFor) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.setRemoteAddr("10.0.0.1");
        if (forwardedFor != null) {
            request.addHeader("X-Forwarded-For", forwardedFor);
        }
        if (account != null) {
            request.setAttribute(USER_ATTRIBUTE, new AuthenticatedUser(account, false));
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }

    @Test
    void thePastTheLimitImportOfAPersonGetsAProblemWithRetryAfterAndAnotherPersonIsNotAffected() throws Exception {
        for (int i = 0; i < 2; i++) {
            assertEquals(200, call("POST", "/api/v1/watchlists/import", 7L, "203.0." + i + ".1").getStatus());
        }
        MockHttpServletResponse refused = call("POST", "/api/v1/watchlists/import", 7L, "203.0.9.1");

        assertEquals(429, refused.getStatus());
        assertTrue(Long.parseLong(refused.getHeader("Retry-After")) >= 1);
        assertTrue(refused.getContentType().startsWith("application/problem+json"));
        JsonNode body = mapper.readTree(refused.getContentAsString());
        assertEquals(429, body.get("status").asInt(0));
        assertTrue(body.get("detail").asString("").startsWith("Too many imports. Try again in "));
        assertEquals(body.get("detail").asString(""), body.get("message").asString(""));
        assertEquals("/api/v1/watchlists/import", body.get("instance").asString(""));
        assertEquals(200, call("POST", "/api/v1/watchlists/import", 8L, "203.0.9.2").getStatus());
        assertEquals(1.0, meters.get("ratelimit.requests").tag("scope", "user").tag("result", "rejected").counter().count());
    }

    @Test
    void theAddressLimitCountsCallsWithoutAPersonAndOnlyTheLastForwardedEntry() throws Exception {
        for (int i = 0; i < 5; i++) {
            assertEquals(200, call("POST", "/api/v1/etf-catalog/US/import", null, "9.9.9." + i + ", 203.0.113.5").getStatus());
        }

        assertEquals(429, call("POST", "/api/v1/etf-catalog/US/import", null, "1.2.3.4, 203.0.113.5").getStatus());
        assertEquals(200, call("POST", "/api/v1/etf-catalog/US/import", null, "203.0.113.6").getStatus());
    }

    @Test
    void theUsersPrefixAndTheTwoImportsAreLimitedAndEverythingElseIsNot() throws Exception {
        assertEquals(200, call("POST", "/api/v1/users/7/watchlists/import", 7L, "203.0.113.5").getStatus());
        assertEquals(200, call("POST", "/api/v1/etf-catalog/IN/import", 7L, "203.0.113.5").getStatus());
        assertEquals(429, call("POST", "/api/v1/watchlists/import", 7L, "203.0.113.5").getStatus());

        for (int i = 0; i < 20; i++) {
            assertEquals(200, call("GET", "/api/v1/watchlists/import", 7L, "203.0.113.5").getStatus());
            assertEquals(200, call("POST", "/api/v1/watchlists", 7L, "203.0.113.5").getStatus());
            assertEquals(200, call("GET", "/api/v1/watchlists/5/export", 7L, "203.0.113.5").getStatus());
        }
    }

    @Test
    void onlyTheImportPathsMatch() {
        assertTrue(ImportRateLimitFilter.isImport("/api/v1/watchlists/import"));
        assertTrue(ImportRateLimitFilter.isImport("/api/v1/watchlists/import/"));
        assertTrue(ImportRateLimitFilter.isImport("/api/v1/users/7/watchlists/import"));
        assertTrue(ImportRateLimitFilter.isImport("/api/v1/etf-catalog/US/import"));
        assertTrue(ImportRateLimitFilter.isImport("/api/v1/users/7/etf-catalog/IN/import"));
        for (String other : new String[] {"/", "/api", "/api/v1/watchlists", "/api/v1/watchlists/5/import",
                "/api/v1/etf-catalog//import", "/api/v1/etf-catalog/US", "/api/v1/users/7/import",
                "/api/v2/watchlists/import", "/x/v1/watchlists/import", "/api/v1/watchlists/import/extra"}) {
            assertEquals(false, ImportRateLimitFilter.isImport(other), other);
        }
    }

    @Test
    void aLimitOfZeroAndTheMasterSwitchTurnTheLimitOff() throws Exception {
        filter = new ImportRateLimitFilter(new RateLimitProperties(true, 0, 0), mapper, meters);
        for (int i = 0; i < 30; i++) {
            assertEquals(200, call("POST", "/api/v1/watchlists/import", 7L, "203.0.113.5").getStatus());
        }
        filter = new ImportRateLimitFilter(new RateLimitProperties(false, 1, 1), mapper, meters);
        for (int i = 0; i < 5; i++) {
            assertEquals(200, call("POST", "/api/v1/watchlists/import", 7L, "203.0.113.5").getStatus());
        }
    }
}
