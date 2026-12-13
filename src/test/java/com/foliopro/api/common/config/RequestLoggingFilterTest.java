package com.foliopro.api.common.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.MDC;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(OutputCaptureExtension.class)
class RequestLoggingFilterTest {
    private final RequestLoggingFilter filter = new RequestLoggingFilter();

    @Test
    void keepsASafeRequestIdAndLeavesTheQueryOutOfTheLog(CapturedOutput output) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/watchlists");
        request.setQueryString("token=secret");
        request.addHeader("X-Request-ID", "abc-123");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertEquals("abc-123", response.getHeader("X-Request-ID"));
        assertTrue(output.getOut().contains("Request completed: GET /api/v1/watchlists status=200"));
        assertFalse(output.getOut().contains("secret"));
        assertNull(MDC.get("requestId"));
    }

    @Test
    void reportsAnEscapingExceptionAsAServerErrorAndRethrowsIt(CapturedOutput output) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/watchlists");

        assertThrows(IllegalStateException.class, () -> filter.doFilter(request, new MockHttpServletResponse(),
                (servletRequest, servletResponse) -> {
                    throw new IllegalStateException("synthetic failure");
                }));

        assertTrue(output.getOut().contains("Request failed: POST /api/v1/watchlists status=500"));
        assertNull(MDC.get("requestId"));
    }
}
